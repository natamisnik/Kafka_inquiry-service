package com.iprody.inquiry.service;

import com.iprody.inquiry.integration.CustomerApiService;
import com.iprody.inquiry.integration.ProductApiService;
import com.iprody.inquiry.kafka.InquiryProducerService;
import com.iprody.inquiry.kafka.dto.ArrangementEvent;
import com.iprody.inquiry.kafka.dto.SagaCompensateEvent;
import com.iprody.inquiry.kafka.dto.SagaInquiryEvent;
import com.iprody.inquiry.service.domain.Inquiry;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;

@Service
@Slf4j
@AllArgsConstructor
public class IprodyManagementService {

    private final CustomerApiService customerApiService;
    private final InquiryProducerService inquiryProducerService;
    private final ProductApiService productApiService;

    public void handlePaymentInquiry(final Inquiry inquiry) {
        customerApiService.getCustomerById(inquiry.getCustomerRefId());
        var productResponse = productApiService.geProductById(inquiry.getProductRefId());

        var sagaEvent = new SagaInquiryEvent(
                inquiry.getGuid(),
                inquiry.getProductRefId(),
                inquiry.getCustomerRefId(),
                productResponse.price(),
                productResponse.currency(),
                Timestamp.from(Instant.now()));
        log.info("Start sent SagaInquiryEvent event: {}", sagaEvent);
        inquiryProducerService.triggerSagaStart(sagaEvent);
    }

    public void handlePaidInquiry(final Inquiry inquiry) {
        var arrangementEvent = new ArrangementEvent(inquiry.getCustomerRefId(), inquiry.getProductRefId());
        log.info("Start sent Arrangement event : {}", arrangementEvent, arrangementEvent);
        inquiryProducerService.notifyArrangementServiceInquiryPaid(arrangementEvent);
    }

    public void handleFailedSaga(final SagaCompensateEvent event) {
        log.info("Start sent Saga compesate event : {}", event);
        inquiryProducerService.triggerSagaCompensate(event);
    }
}
