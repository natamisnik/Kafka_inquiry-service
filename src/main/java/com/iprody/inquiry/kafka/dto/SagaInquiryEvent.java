package com.iprody.inquiry.kafka.dto;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.UUID;

public record SagaInquiryEvent(UUID inquiryRefId, UUID productRefId, UUID customerRefId,
                               BigDecimal amount, String currency, Timestamp timestamp) {
}
