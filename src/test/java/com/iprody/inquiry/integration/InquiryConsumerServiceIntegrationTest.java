package com.iprody.inquiry.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iprody.inquiry.kafka.dto.ArrangementEvent;
import com.iprody.inquiry.kafka.dto.PaymentEvent;
import com.iprody.inquiry.kafka.dto.PaymentStatus;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.domain.Status;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockserver.matchers.Times;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.iprody.inquiry.integration.TestData.CUSTOMER_RESPONSE;
import static com.iprody.inquiry.integration.TestData.INQUIRY_PAYMENT;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

@SpringBootTest
@ActiveProfiles("test")
@Slf4j
public class InquiryConsumerServiceIntegrationTest extends KafkaTestContainerConfig {

    @Autowired
    private KafkaTemplate<String, PaymentEvent> kafkaTemplate;

    @Autowired
    private InquiryService inquiryService;

    @Autowired
    private ObjectMapper objectMapper;

    private UUID inquiryGuid;

    @Value("${spring.kafka.topics.payment-to-inquiry-topic}")
    private String paymentToInquiryTopic;

    @Value("${spring.kafka.topics.inquiry-to-arrangement-topic}")
    private String inquiryToArrangementTopic;

    private static final String CUSTOMER_API = "/api/customers";

    private static final HttpStatusCode HTTP_404 = HttpStatus.NOT_FOUND;
    private static final HttpStatusCode HTTP_200 = HttpStatus.OK;

    @Autowired
    private CustomerApiService customerApiService;

    private Consumer<String, ArrangementEvent> arrangementTestConsumer;

    private static final int TIMEOUT = 10;

    private static final Duration POLL_INTERVAL = Duration.ofMillis(500);

    private final MockServerIntegrationContainer mockServerIntegrationContainer =
            MockServerIntegrationContainer.mockServerIntegrationContainer();

    @Autowired
    private KafkaListenerEndpointRegistry registry;

    @BeforeEach
    void setUp() {
        registry.getListenerContainers()
                .forEach(c -> ContainerTestUtils.waitForAssignment(c, PARTITION_COUNT));
        inquiryGuid = inquiryService.saveInquiry(INQUIRY_PAYMENT).getGuid();
        arrangementTestConsumer = createTestConsumer(
                inquiryToArrangementTopic,
                "test-arrangement-consumer-" + UUID.randomUUID()
        );
        var ipPort = mockServerIntegrationContainer.getMockServerContainer().getHost()
                + ":" + mockServerIntegrationContainer.getMockServerContainer().getServerPort();
        ReflectionTestUtils.setField(
                customerApiService,
                "customerApi",
                "http://" + ipPort + CUSTOMER_API
        );
    }

    @AfterEach
    void tearDown() {
        if (arrangementTestConsumer != null) {
            arrangementTestConsumer.close();
        }
    }

    @Test
    void shouldProcessPaymentEventSuccessfullyIfApproved() throws JsonProcessingException {

        PaymentEvent paymentEvent = new PaymentEvent(inquiryGuid, PaymentStatus.APPROVED);
        String expectedResponse = objectMapper.writeValueAsString(CUSTOMER_RESPONSE);
        mockCustomerService(HTTP_200, expectedResponse);

        kafkaTemplate.send(paymentToInquiryTopic,
                paymentEvent.inquiryRefId().toString(), paymentEvent);
        kafkaTemplate.flush();

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    var inquiry = inquiryService.getInquiry(inquiryGuid);
                    Assertions.assertEquals(Status.PAID, inquiry.getStatus());
                });

        ConsumerRecord<String, ArrangementEvent> sentArrangementRecord =
                pollSingleRecord(arrangementTestConsumer);

        assertNotNull(sentArrangementRecord,
                "ArrangementEvent successfully sent to topic");
        verifyCustomerMockServerRequest();
    }
    @Test
    void shouldProcessPaymentEventSuccessfullyIfApprovedAndCustomerNotFound() throws JsonProcessingException {

        PaymentEvent paymentEvent = new PaymentEvent(inquiryGuid, PaymentStatus.APPROVED);
        String expectedResponse = "Customer not found";
        mockCustomerService(HTTP_404, expectedResponse);

        kafkaTemplate.send(paymentToInquiryTopic,
                paymentEvent.inquiryRefId().toString(), paymentEvent);
        kafkaTemplate.flush();

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    var inquiry = inquiryService.getInquiry(inquiryGuid);
                    Assertions.assertEquals(Status.PAID, inquiry.getStatus());
                });

        ConsumerRecord<String, ArrangementEvent> record =
                pollSingleRecord(arrangementTestConsumer);

        Assertions.assertNull(record);
        verifyCustomerMockServerRequest();
    }

    @Test
    void shouldProcessPaymentEventSuccessfullyIfDeclined() {
        PaymentEvent paymentEvent = new PaymentEvent(inquiryGuid, PaymentStatus.DECLINED);

        kafkaTemplate.send(paymentToInquiryTopic,
                paymentEvent.inquiryRefId().toString(), paymentEvent);
        kafkaTemplate.flush();

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    var inquiry = inquiryService.getInquiry(inquiryGuid);
                    Assertions.assertEquals(Status.REJECTED, inquiry.getStatus());
                });

        ConsumerRecord<String, ArrangementEvent> record =
                pollSingleRecord(arrangementTestConsumer);

        Assertions.assertNull(record);
    }

    private <T> Consumer<String, T> createTestConsumer(
            final String topic,
            final String groupId) {

        Map<String, Object> consumerProps = new HashMap<>();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA_CONTAINER.getBootstrapServers());
        consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                JsonDeserializer.class);
        consumerProps.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        consumerProps.put(JsonDeserializer.VALUE_DEFAULT_TYPE, ArrangementEvent.class.getName());

        Consumer<String, T> consumer =
                new DefaultKafkaConsumerFactory<String, T>(consumerProps)
                        .createConsumer();
        consumer.subscribe(Collections.singletonList(topic));
        consumer.poll(POLL_INTERVAL);
        log.debug("Test consumer created");
        return consumer;
    }

    private <T> ConsumerRecord<String, T> pollSingleRecord(
            final Consumer<String, T> consumer) {

        ConsumerRecords<String, T> records =
                consumer.poll(POLL_INTERVAL);

        return records.isEmpty() ? null : records.iterator().next();
    }

    public void mockCustomerService(final HttpStatusCode httpStatusCode, final String body) {

        mockServerIntegrationContainer
                .getMockServerClient()
                .when(request().withMethod("GET").withPath(CUSTOMER_API + "/.*"), Times.exactly(1))
                .respond(response()
                        .withStatusCode(httpStatusCode.value())
                        .withBody(body)
                        .withHeader("Content-Type", "application/json"));
    }

    public void verifyCustomerMockServerRequest() {
        mockServerIntegrationContainer
                .getMockServerClient()
                .verify(request().withMethod("GET").withPath(CUSTOMER_API + "/.*"));
    }
}
