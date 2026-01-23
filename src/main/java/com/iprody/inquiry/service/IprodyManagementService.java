package com.iprody.inquiry.service;

import com.iprody.inquiry.integration.CustomerApiService;
import com.iprody.inquiry.integration.PaymentApiService;
import com.iprody.inquiry.integration.ProductApiService;
import com.iprody.inquiry.integration.domain.PaymentData;
import com.iprody.inquiry.kafka.InquiryProducerService;
import com.iprody.inquiry.kafka.dto.ArrangementEvent;
import com.iprody.inquiry.kafka.dto.PaymentStatus;
import com.iprody.inquiry.service.domain.Inquiry;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@AllArgsConstructor
public class IprodyManagementService {

    private final CustomerApiService customerApiService;
    private final InquiryProducerService inquiryProducerService;
    private final ProductApiService productApiService;
    private final PaymentApiService paymentApiService;

    public void handlePaidInquiry(final Inquiry inquiry) {
        var customerResponse = customerApiService.getCustomerById(inquiry.getCustomerRefId());
        var arrangementEvent = new ArrangementEvent(customerResponse.profileRefId(), inquiry.getProductRefId());
        log.info("Customer response received {}. Start sent Arrangement event: {}", customerResponse, arrangementEvent);
        notifyArrangementService(arrangementEvent);
    }

    public void notifyArrangementService(final ArrangementEvent arrangementEvent) {
        inquiryProducerService.send(arrangementEvent);
    }

    public void handlePaymentInquiry(final Inquiry inquiry) {
        var productResponse = productApiService.geProductById(inquiry.getProductRefId());
        var payment = new PaymentData(
                inquiry.getGuid().toString(),
                productResponse.price(),
                productResponse.currency(),
                PaymentStatus.RECEIVED);
        paymentApiService.triggerPayment(payment);
    }
}
