package com.iprody.inquiry.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iprody.inquiry.kafka.dto.SagaInquiryEvent;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockserver.matchers.Times;
import org.mockserver.verify.VerificationTimes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.iprody.inquiry.integration.TestData.*;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Slf4j
public class SagaStartIntegrationTest extends KafkaTestContainerConfig {

    private static final String PRODUCT_API = "/api/products";
    private static final String CUSTOMER_API = "/api/customers";

    private static final HttpStatusCode HTTP_200 = HttpStatus.OK;

    private static final int TIMEOUT = 10;
    private static final Duration POLL_INTERVAL = Duration.ofMillis(200);

    @Autowired
    private CustomerApiService customerApiService;

    @Value("${spring.kafka.topics.saga-inquiry-started-topic}")
    private String sagaStartTopic;

    @Autowired
    private ProductApiService productApiService;

    @Autowired
    private InquiryService inquiryService;

    @Autowired
    private ObjectMapper objectMapper;

    private final MockServerIntegrationContainer mockServerIntegrationContainer =
            MockServerIntegrationContainer.mockServerIntegrationContainer();

    private UUID inquiryGuid;

    private MockMvc mockMvc;

    private static final String INQUIRY_API = "/api/inquiry";

    private Consumer<String, SagaInquiryEvent> sagaEventConsumer;

    @Autowired
    private WebApplicationContext context;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .build();

        var ipPort = mockServerIntegrationContainer.getMockServerContainer().getHost()
                + ":" + mockServerIntegrationContainer.getMockServerContainer().getServerPort();

        ReflectionTestUtils.setField(
                productApiService,
                "productApi",
                "http://" + ipPort + PRODUCT_API
        );

        ReflectionTestUtils.setField(
                customerApiService,
                "customerApi",
                "http://" + ipPort + CUSTOMER_API
        );

        sagaEventConsumer = createSagaEventConsumer(
                sagaStartTopic,
                "test-saga-consumer-" + UUID.randomUUID()
        );

        inquiryGuid = inquiryService.saveInquiry(INQUIRY_NEW).getGuid();
    }

    @AfterEach
    void tearDown() {
        if (sagaEventConsumer != null) {
            sagaEventConsumer.close();
        }

    }

    @Test
    void shouldTriggerSagaStartByPaymentStatusChange() throws Exception {

        String expectedResponse = objectMapper.writeValueAsString(PRODUCT_RESPONSE);
        mockProductService(HTTP_200, expectedResponse);
        mockCustomerService(HTTP_200);

        mockMvc.perform(put(INQUIRY_API + "/{guid}",
                        inquiryGuid)
                        .content(objectMapper.writeValueAsString(INQUIRY_PAYMENT_INTEGRATION))
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk());

        verifyMockServerRequest("GET", PRODUCT_API + "/.*", VerificationTimes.once());
        verifyMockServerRequest("GET", CUSTOMER_API + "/.*", VerificationTimes.once());

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    ConsumerRecord<String, SagaInquiryEvent> record =
                            pollSingleRecord(sagaEventConsumer);

                    assertNotNull(record, "SagaInquiryEvent should be sent");
                    assertNotNull(record.value(), "SagaInquiryEvent value should not be null");

                    SagaInquiryEvent event = record.value();
                    assertEquals(inquiryGuid, event.inquiryRefId());
                    assertNotNull(event.productRefId());
                    assertNotNull(event.customerRefId());
                    assertNotNull(event.amount());
                    assertNotNull(event.currency());
                    assertNotNull(event.timestamp());
                });

        Inquiry updatedInquiry = inquiryService.getInquiry(inquiryGuid);
        assertEquals(Status.PAYMENT, updatedInquiry.getStatus());
    }

    @Test
    void shouldNotTriggerSagaStartEventWhenStatusNotChanged() throws Exception {

        INQUIRY_NEW.setStatus(Status.NEW);
        inquiryService.saveInquiry(INQUIRY_NEW);

        mockMvc.perform(put(INQUIRY_API + "/{guid}", inquiryGuid)
                        .content(objectMapper.writeValueAsString(INQUIRY_STATUS_IN_PROGRESS))
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk());


        verifyMockServerRequest("GET", PRODUCT_API + "/.*", VerificationTimes.never());
        verifyMockServerRequest("GET", CUSTOMER_API + "/.*", VerificationTimes.never());

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    ConsumerRecord<String, SagaInquiryEvent> record =
                            pollSingleRecord(sagaEventConsumer);
                    assertNull(record, "No SagaInquiryEvent should be sent");
                });
    }


    public void mockProductService(final HttpStatusCode httpStatusCode, final String body) {
        mockServerIntegrationContainer
                .getMockServerClient()
                .when(request().withMethod("GET").withPath(PRODUCT_API + "/.*"), Times.exactly(1))
                .respond(response()
                        .withStatusCode(httpStatusCode.value())
                        .withBody(body)
                        .withHeader("Content-Type", "application/json"));
    }

    public void mockCustomerService(final HttpStatusCode httpStatusCode) {
        mockServerIntegrationContainer
                .getMockServerClient()
                .when(request().withMethod("GET").withPath(CUSTOMER_API + "/.*"), Times.exactly(1))
                .respond(response()
                        .withStatusCode(httpStatusCode.value())
                        .withHeader("Content-Type", "application/json"));
    }

    public void verifyMockServerRequest(final String method, final String api, final VerificationTimes time) {
        mockServerIntegrationContainer
                .getMockServerClient()
                .verify(request().withMethod(method).withPath(api), time);
    }

    private Consumer<String, SagaInquiryEvent> createSagaEventConsumer(final String topic, final String groupId) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA_CONTAINER.getBootstrapServers());

        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
    StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
    JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        props.put(JsonDeserializer.TYPE_MAPPINGS,
            "sagaInquiryEvent:com.iprody.inquiry.kafka.dto.SagaInquiryEvent");

    Consumer<String, SagaInquiryEvent> consumer =
            new DefaultKafkaConsumerFactory<String, SagaInquiryEvent>(props)
                    .createConsumer(groupId, "client-" + UUID.randomUUID());
        consumer.subscribe(Collections.singletonList(topic));
        consumer.poll(POLL_INTERVAL);
        return consumer;
}

    private <T> ConsumerRecord<String, T> pollSingleRecord(final Consumer<String, T> consumer) {
        ConsumerRecords<String, T> records = consumer.poll(Duration.ofSeconds(2));
        return records.isEmpty() ? null : records.iterator().next();
    }
}
