package com.iprody.inquiry.kafka.dto;

import java.sql.Timestamp;
import java.util.UUID;

public record SagaPaymentEvent(
        UUID inquiryRefId,
        UUID paymentRefId,
        PaymentStatus status,
        String errorReason,
        Timestamp timestamp) {
}
