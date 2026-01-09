package com.iprody.inquiry.kafka.dto;

import java.util.UUID;

public record PaymentEvent(UUID inquiryRefId, PaymentStatus paymentStatus) {

}
