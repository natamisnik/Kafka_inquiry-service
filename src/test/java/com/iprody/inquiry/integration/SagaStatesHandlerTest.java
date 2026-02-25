package com.iprody.inquiry.integration;


import com.iprody.inquiry.kafka.dto.*;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.errors.RecordDeserializationException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.iprody.inquiry.integration.TestData.INQUIRY_PAYMENT;
import static org.awaitility.Awaitility.await;
import static org.junit.Assert.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@ActiveProfiles("test")
@Slf4j
public class SagaStatesHandlerTest extends KafkaTestContainerConfig {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private InquiryService inquiryService;

    private UUID inquiryGuid;

    @Value("${spring.kafka.topics.saga-payment-completed-topic}")
    private String paymentCompletedTopic;

    @Value("${spring.kafka.topics.saga-payment-failed-topic}")
    private String paymentFailedTopic;

    @Value("${spring.kafka.topics.saga-arrangement-completed-topic}")
    private String arrangementCompletedTopic;

    @Value("${spring.kafka.topics.saga-arrangement-failed-topic}")
    private String arrangementFailedTopic;
    @Value("${spring.kafka.topics.inquiry-to-arrangement-topic}")
    private String inquiryToArrangementTopic;

    @Value("${spring.kafka.topics.saga-compensate-topic}")
    private String sagaCompensateTopic;

    private static final int TIMEOUT = 10;
    private static final Duration POLL_INTERVAL = Duration.ofMillis(200);

    private Consumer<String, SagaCompensateEvent> compensateEventConsumer;

    @Autowired
    private KafkaListenerEndpointRegistry registry;

    @BeforeEach
    void setUp() {
        registry.getListenerContainers()
                .forEach(c -> ContainerTestUtils.waitForAssignment(c, PARTITION_COUNT));
        inquiryGuid = inquiryService.saveInquiry(INQUIRY_PAYMENT).getGuid();

        compensateEventConsumer = createCompensateEventConsumer(
                sagaCompensateTopic,
                "test-compensate-consumer-" + UUID.randomUUID()
        );

    }

    @AfterEach
    void tearDown() {

        if (compensateEventConsumer != null) {
            compensateEventConsumer.close();
        }
    }

    @Test
    void shouldProcessPaymentEventSuccessfullyIfApproved() {

        SagaPaymentEvent paymentEvent = new SagaPaymentEvent(inquiryGuid, UUID.randomUUID(),
                PaymentStatus.APPROVED, null, Timestamp.from(Instant.now()));
        Consumer<String, ArrangementEvent> arrangementConsumer = createArrangementEventConsumer(
                inquiryToArrangementTopic,
                "test-arrangement-consumer-" + UUID.randomUUID()
        );

        kafkaTemplate.send(paymentCompletedTopic,
                paymentEvent.inquiryRefId().toString(), paymentEvent);
        kafkaTemplate.flush();

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    var inquiry = inquiryService.getInquiry(inquiryGuid);
                    Assertions.assertEquals(Status.PAID, inquiry.getStatus());
                });

        ConsumerRecord<String, ArrangementEvent> sentArrangementRecord =
                pollSingleRecord(arrangementConsumer);

        assertNotNull(sentArrangementRecord,
                "ArrangementEvent successfully sent to topic");
        arrangementConsumer.close();
    }

    @Test
    void shouldProcessArrangementCompletedSuccessfully() {
        SagaArrangementEvent arrangementEvent = new SagaArrangementEvent(
                inquiryGuid,
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                Timestamp.from(Instant.now())
        );

        kafkaTemplate.send(arrangementCompletedTopic,
                arrangementEvent.inquiryRefId().toString(), arrangementEvent);
        kafkaTemplate.flush();

        ConsumerRecord<String, SagaCompensateEvent> compensateRecord =
                pollSingleRecord(compensateEventConsumer);
        assertNull(compensateRecord, "No compensate event should be sent");
    }

    @Test
    void shouldProcessPaymentFailedAndSendCompensateEvent() {
        String errorReason = "Insufficient funds";

        SagaPaymentEvent paymentEvent = new SagaPaymentEvent(
                inquiryGuid,
                UUID.randomUUID(),
                PaymentStatus.DECLINED,
                errorReason,
                Timestamp.from(Instant.now())
        );
        kafkaTemplate.send(paymentFailedTopic,
                paymentEvent.inquiryRefId().toString(), paymentEvent);
        kafkaTemplate.flush();
        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    Inquiry inquiry = inquiryService.getInquiry(inquiryGuid);
                    assertEquals(Status.REJECTED, inquiry.getStatus());
                });

        ConsumerRecord<String, SagaCompensateEvent> compensateRecord =
                pollSingleRecord(compensateEventConsumer);

        assertNotNull(compensateRecord, "Compensate event should be sent");
        SagaCompensateEvent compensateEvent = compensateRecord.value();
        assertNotNull(compensateEvent);
        assertEquals(inquiryGuid, compensateEvent.inquiryRefId());
        assertEquals(FailedStepType.PAYMENT, compensateEvent.failedStep());
        assertEquals(errorReason, compensateEvent.reason());
    }

    @Test
    void shouldProcessArrangementFailedAndSendCompensateEvent() {
        String errorReason = "Arrangement creation failed";

        SagaArrangementEvent arrangementEvent = new SagaArrangementEvent(
                inquiryGuid,
                UUID.randomUUID(),
                UUID.randomUUID(),
                errorReason,
                Timestamp.from(Instant.now())
        );

        kafkaTemplate.send(arrangementFailedTopic,
                arrangementEvent.inquiryRefId().toString(), arrangementEvent);
        kafkaTemplate.flush();

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    Inquiry inquiry = inquiryService.getInquiry(inquiryGuid);
                    assertEquals(Status.REJECTED, inquiry.getStatus());
                });

        ConsumerRecord<String, SagaCompensateEvent> compensateRecord =
                pollSingleRecord(compensateEventConsumer);

        assertNotNull(compensateRecord, "Compensate event should be sent");
        SagaCompensateEvent compensateEvent = compensateRecord.value();
        assertNotNull(compensateEvent);
        assertEquals(inquiryGuid, compensateEvent.inquiryRefId());
        assertEquals(FailedStepType.ARRANGEMENT, compensateEvent.failedStep());
        assertEquals(errorReason, compensateEvent.reason());
    }

    private Consumer<String, ArrangementEvent> createArrangementEventConsumer(
            final String topic, final String groupId) {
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
                "arrangementEvent:com.iprody.inquiry.kafka.dto.ArrangementEvent");

        Consumer<String, ArrangementEvent> consumer =
                new DefaultKafkaConsumerFactory<String, ArrangementEvent>(props)
                        .createConsumer(groupId, "client-" + UUID.randomUUID());
        consumer.subscribe(Collections.singletonList(topic));
        consumer.poll(POLL_INTERVAL);
        return consumer;
    }

    private Consumer<String, SagaCompensateEvent> createCompensateEventConsumer(
            final String topic, final String groupId) {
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
                "sagaCompensateEvent:com.iprody.inquiry.kafka.dto.SagaCompensateEvent");

        Consumer<String, SagaCompensateEvent> consumer =
                new DefaultKafkaConsumerFactory<String, SagaCompensateEvent>(props)
                        .createConsumer(groupId, "client-" + UUID.randomUUID());
        consumer.subscribe(Collections.singletonList(topic));
        consumer.poll(POLL_INTERVAL);
        return consumer;
    }

    private <T> ConsumerRecord<String, T> pollSingleRecord(final Consumer<String, T> consumer) {
        try {
            ConsumerRecords<String, T> records = consumer.poll(POLL_INTERVAL);

            if (records.isEmpty()) {
                log.debug("No records received");
                return null;
            }

            ConsumerRecord<String, T> record = records.iterator().next();
            log.debug("Received record at offset {}: {}", record.offset(), record.value());

            return record;
        } catch (RecordDeserializationException e) {
            log.error("Deserialization error, skipping problematic record at offset {}", e.offset());
            return null;
        } catch (Exception e) {
            log.error("Error polling records", e);
            return null;
        }
    }
}
