package com.iprody.inquiry.integration;

import com.iprody.inquiry.integration.domain.CustomerResponse;
import com.iprody.inquiry.service.exception.AppException;
import com.iprody.inquiry.service.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import java.util.UUID;

@Service
@Slf4j
public class CustomerApiService {

    private final RestTemplate restTemplate;
    private final String customerApi;

    public CustomerApiService(
            final @Value("${app.services.customer.api.get}") String customerApi,
            final RestTemplate restTemplate
    ) {
        this.restTemplate = restTemplate;
        this.customerApi = customerApi;
    }

    public CustomerResponse getCustomerById(final UUID customerRefId) {
        try {
            log.info("Getting customer by id {}", customerRefId);
            return restTemplate.getForEntity(customerApi + "/" + customerRefId, CustomerResponse.class).getBody();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw new NotFoundException("Customer reference not found", customerRefId);
            } else {
                throw new AppException("Customer service error  " + e.getStatusCode()
                        + " " + e.getResponseBodyAsString());
            }
        }  catch (ResourceAccessException e) {
            throw new AppException("Cannot connect to customer service");
        }
    }
}
