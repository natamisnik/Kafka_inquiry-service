package com.iprody.inquiry.integration.domain;

import com.iprody.inquiry.kafka.dto.PaymentStatus;

import java.math.BigDecimal;

public record PaymentData(String inquiryRefId, BigDecimal amount, String currency, PaymentStatus status) {
}
