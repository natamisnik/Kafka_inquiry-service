package com.iprody.inquiry.kafka;

import com.iprody.inquiry.kafka.dto.PaymentEvent;
import com.iprody.inquiry.kafka.dto.PaymentStatus;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.domain.Status;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.iprody.inquiry.kafka.TestData.INQUIRY_PAYMENT;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
public class InquiryConsumerServiceIntegrationTest extends KafkaTestContainerConfig {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private InquiryService inquiryService;

    private UUID inquiryGuid;

    @Value("${spring.kafka.topics.payment-to-inquiry-topic}")
    private String paymentToInquiryTopic;

    private static final int TIMEOUT = 10;

    private static final Duration POLL_INTERVAL = Duration.ofMillis(200);

    @Autowired
    private KafkaListenerEndpointRegistry registry;

    @BeforeEach
    void setUp() {
        registry.getListenerContainers()
                .forEach(c -> ContainerTestUtils.waitForAssignment(c, PARTITION_COUNT));
        inquiryGuid = inquiryService.saveInquiry(INQUIRY_PAYMENT).getGuid();
    }

    @Test
    void shouldProcessPaymentEventSuccessfullyIfApproved() {
        PaymentEvent paymentEvent = new PaymentEvent(inquiryGuid, PaymentStatus.APPROVED);

        kafkaTemplate.send(paymentToInquiryTopic,
                paymentEvent.inquiryRefId().toString(), paymentEvent);
        kafkaTemplate.flush();

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    var inquiry = inquiryService.getInquiry(inquiryGuid);
                    Assertions.assertEquals(Status.PAID, inquiry.getStatus());
                });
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
    }
}
