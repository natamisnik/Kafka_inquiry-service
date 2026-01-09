package com.iprody.inquiry.kafka;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;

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
}
