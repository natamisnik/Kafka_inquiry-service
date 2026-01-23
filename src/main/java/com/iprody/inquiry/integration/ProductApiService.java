package com.iprody.inquiry.integration;

import com.iprody.inquiry.integration.domain.ProductResponse;
import com.iprody.inquiry.service.exception.AppException;
import com.iprody.inquiry.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class ProductApiService {

    private final RestTemplate restTemplate;
    @Value("${app.services.product.api.get}") private String productApi;


    public ProductResponse geProductById(final UUID productRefId) {
        try {
            log.info("Getting product by id {}", productRefId);
            return restTemplate.getForEntity(productApi + "/" + productRefId, ProductResponse.class).getBody();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw new NotFoundException("Product reference not found", productRefId);
            } else {
                throw new AppException("Product service error  " + e.getStatusCode()
                        + " " + e.getResponseBodyAsString());
            }
        } catch (ResourceAccessException e) {
            throw new AppException("Cannot connect to product service");
        }
    }
}
