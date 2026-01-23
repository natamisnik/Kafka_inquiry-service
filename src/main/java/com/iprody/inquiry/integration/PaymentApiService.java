package com.iprody.inquiry.integration;

import com.iprody.inquiry.integration.domain.PaymentData;
import com.iprody.inquiry.integration.domain.PaymentDto;
import com.iprody.inquiry.service.exception.AppException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentApiService {

    private final RestTemplate restTemplate;
    @Value("${app.services.payment.api.post}") private String paymentApi;


    public void triggerPayment(final PaymentData paymentData) {
        try {
            log.info("Create payment by payment service {}", paymentData);
            var response = restTemplate.postForEntity(paymentApi, paymentData, PaymentDto.class).getBody();
            log.info("Payment created by payment service {}", response);
        } catch (HttpClientErrorException e) {
            throw new AppException("Payment service error  " + e.getStatusCode()
                    + " " + e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            throw new AppException("Cannot connect to payment service");
        }
    }
}
