package com.iprody.inquiry.kafka;

import com.iprody.inquiry.kafka.dto.PaymentEvent;
import com.iprody.inquiry.kafka.dto.PaymentStatus;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Slf4j
public class InquiryConsumerService {

    private final InquiryService inquiryService;

    public InquiryConsumerService(final InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    @KafkaListener(
            topics = "${spring.kafka.topics.payment-to-inquiry-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumeInquiry(@Payload final PaymentEvent payment) {
        log.info("Received payment event: {}", payment);
        if (isValid(payment)) {
            processInquiry(payment);
        } else {
            log.error("Invalid payment event received: {}", payment);
        }
    }

    private void processInquiry(final PaymentEvent event) {
        Inquiry inquiry;
        try {
            inquiry = inquiryService.getInquiry(event.inquiryRefId());
        } catch (NotFoundException e) {
            log.error("Inquiry not found: {}", event.inquiryRefId());
            return;
        }
        if (Objects.equals(event.paymentStatus(), PaymentStatus.APPROVED)) {
            inquiry.setStatus(Status.PAID);
        } else {
            inquiry.setStatus(Status.REJECTED);
        }
        inquiryService.saveInquiry(inquiry);
        log.info("Inquiry processed with new payment status: {}", inquiry);
    }

    private boolean isValid(final PaymentEvent event) {
        return event != null
                && event.inquiryRefId() != null
                && event.paymentStatus() != null;
    }
}
