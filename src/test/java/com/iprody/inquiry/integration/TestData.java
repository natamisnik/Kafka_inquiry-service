package com.iprody.inquiry.integration;

import com.iprody.inquiry.controller.dto.InquiryUpdateDataDto;
import com.iprody.inquiry.integration.domain.CustomerResponse;
import com.iprody.inquiry.integration.domain.ProductResponse;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

public class TestData {

    public static final Inquiry INQUIRY_PAYMENT = new Inquiry(
            null,
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "Telegam",
            null,
            Status.PAYMENT,
            null,
            Timestamp.from(Instant.now()),
            null);

    public static final Inquiry INQUIRY_NEW = new Inquiry(
            null,
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "Telegam",
            null,
            Status.NEW,
            null,
            Timestamp.from(Instant.now()),
            null);

    public static final InquiryUpdateDataDto INQUIRY_PAYMENT_INTEGRATION = new InquiryUpdateDataDto(
            Status.PAYMENT,
            null,
            null);

    public static final InquiryUpdateDataDto INQUIRY_STATUS_IN_PROGRESS = new InquiryUpdateDataDto(
            Status.IN_PROGRESS,
            null,
            null);

    public static final CustomerResponse CUSTOMER_RESPONSE =
            new CustomerResponse(
                    UUID.randomUUID(),
                    "Harry",
                    "Potter",
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    "8",
                    "RUS",
                    null,
                    "harry@potter.com",
                    "@harry_potter",
                    null,
                    null
            );

    public static final ProductResponse PRODUCT_RESPONSE = new ProductResponse(
            UUID.randomUUID(),
            null,
            null,
            BigDecimal.valueOf(1000),
            "RUB",
            null,
            true,
            null,
            null);
}
