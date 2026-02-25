package com.iprody.inquiry.kafka;

import com.iprody.inquiry.kafka.dto.*;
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

import java.sql.Timestamp;
import java.time.Instant;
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
            topics = "${spring.kafka.topics.saga-payment-completed-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumePaymentComplete(@Payload final SagaPaymentEvent payment) {
        log.info("Received saga payment event: {}", payment);
       try {
           if (isSagaPaymentEventValid(payment)) {
               processInquiry(payment);
           } else {
               log.error("Invalid payment event received: {}", payment);
           }
       } catch (AppException e) {
           log.error("Exception by handle paid inquiry with id : {}", payment.inquiryRefId(), e);
       }
    }

    @KafkaListener(
            topics = "${spring.kafka.topics.saga-arrangement-completed-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumeArrangementComplete(@Payload final SagaArrangementEvent arrangementEvent) {
            if (isSagaArrangementEventValid(arrangementEvent)) {
                log.info("Received Saga Arrangement  completed Event {}", arrangementEvent);
            } else {
                log.error("Invalid arrangement event received: {}", arrangementEvent);
            }
    }

    @KafkaListener(
            topics = "${spring.kafka.topics.saga-payment-failed-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumePaymentFailedEvent(@Payload final SagaPaymentEvent payment) {
        log.info("Received saga payment failed event: {}", payment);
        try {
            if (isSagaPaymentEventValid(payment)) {
                var failedSagaEvent = new SagaCompensateEvent(
                        payment.inquiryRefId(),
                        FailedStepType.PAYMENT,
                        payment.errorReason(),
                        Timestamp.from(Instant.now()));
                processFailedInquiry(failedSagaEvent);
            } else {
                log.error("Invalid payment event received: {}", payment);
            }
        }  catch (AppException e) {
            log.error("Exception by handle saga payment failed with id : {}", payment.inquiryRefId(), e);
        }
    }

    @KafkaListener(
            topics = "${spring.kafka.topics.saga-arrangement-failed-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumeArrangementFailedEvent(@Payload final SagaArrangementEvent event) {
        log.info("Received saga arrangement failed event: {}", event);
        try {
            if (isSagaArrangementEventValid(event)) {
                var failedSagaEvent = new SagaCompensateEvent(
                        event.inquiryRefId(),
                        FailedStepType.ARRANGEMENT,
                        event.errorReason(),
                        Timestamp.from(Instant.now()));
                processFailedInquiry(failedSagaEvent);
            } else {
                log.error("Invalid arrangement event received: {}", event);
            }
        }  catch (AppException e) {
            log.error("Exception by handle saga arrangement failed with id : {}", event.inquiryRefId(), e);
        }
    }

    private void processInquiry(final SagaPaymentEvent event) {
        Inquiry inquiry;
        try {
            inquiry = inquiryService.getInquiry(event.inquiryRefId());
        } catch (NotFoundException e) {
            log.error("Inquiry not found: {}", event.inquiryRefId());
            return;
        }
        if (Objects.equals(event.status(), PaymentStatus.APPROVED)) {
            inquiry.setStatus(Status.PAID);
            inquiryService.saveInquiry(inquiry);
            iprodyManagementService.handlePaidInquiry(inquiry);
        }
        log.info("Inquiry processed with new payment status: {}", inquiry);
    }

    private void processFailedInquiry(final SagaCompensateEvent event) {
        Inquiry inquiry;
        try {
            inquiry = inquiryService.getInquiry(event.inquiryRefId());
        } catch (NotFoundException e) {
            log.error("Inquiry not found: {}", event.inquiryRefId());
            return;
        }
        inquiry.setStatus(Status.REJECTED);
        inquiryService.saveInquiry(inquiry);
        iprodyManagementService.handleFailedSaga(event);
    }


    private boolean isSagaPaymentEventValid(final SagaPaymentEvent event) {
        return event != null
                && event.inquiryRefId() != null
                && event.status() != null;
    }

    private boolean isSagaArrangementEventValid(final SagaArrangementEvent event) {
        return event != null
                && event.inquiryRefId() != null;
    }
}
