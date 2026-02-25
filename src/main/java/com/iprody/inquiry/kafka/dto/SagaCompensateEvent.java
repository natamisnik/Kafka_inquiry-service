package com.iprody.inquiry.kafka.dto;

import java.sql.Timestamp;
import java.util.UUID;

public record SagaCompensateEvent(UUID inquiryRefId, FailedStepType failedStep, String reason, Timestamp timestamp) {
}
