package com.iprody.inquiry.kafka;

import com.iprody.inquiry.kafka.dto.PaymentEvent;
import com.iprody.inquiry.kafka.dto.PaymentStatus;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.IprodyManagementService;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.AppException;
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
    private final IprodyManagementService iprodyManagementService;

    public InquiryConsumerService(final InquiryService inquiryService,
                                  final IprodyManagementService iprodyManagementService) {
        this.inquiryService = inquiryService;
        this.iprodyManagementService = iprodyManagementService;
    }

    @KafkaListener(
            topics = "${spring.kafka.topics.payment-to-inquiry-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumeInquiry(@Payload final PaymentEvent payment) {
        log.info("Received payment event: {}", payment);
       try {
           if (isValid(payment)) {
               processInquiry(payment);
           } else {
               log.error("Invalid payment event received: {}", payment);
           }
       } catch (NotFoundException e) {
           log.error("Customer not found for inquiry guid {}", payment.inquiryRefId());
       } catch (AppException e) {
           log.error("Exception by handle paid inquiry with id : {}", payment.inquiryRefId(), e);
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
            inquiryService.saveInquiry(inquiry);
            iprodyManagementService.handlePaidInquiry(inquiry);
        } else {
            inquiry.setStatus(Status.REJECTED);
            inquiryService.saveInquiry(inquiry);
        }
        log.info("Inquiry processed with new payment status: {}", inquiry);
    }

    private boolean isValid(final PaymentEvent event) {
        return event != null
                && event.inquiryRefId() != null
                && event.paymentStatus() != null;
    }
}
