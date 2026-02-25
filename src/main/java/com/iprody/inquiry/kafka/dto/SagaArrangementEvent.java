package com.iprody.inquiry.kafka.dto;

import java.sql.Timestamp;
import java.util.UUID;

public record SagaArrangementEvent(
        UUID inquiryRefId,
        UUID groupRefId,
        UUID memberRefId,
        String errorReason,
        Timestamp timestamp) {
}
