package com.iprody.inquiry.integration.domain;

import com.iprody.inquiry.kafka.dto.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentDto(
        String guid,
        String inquiryRefId,
        BigDecimal amount,
        String currency,
        String transactionRefId,
        PaymentStatus status,
        String note,
        Instant createdAt,
        Instant updatedAt) {
}
