package com.iprody.inquiry.repo;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

public class TestData {

    public static final Inquiry INQUIRY_NEW = new Inquiry(
            null,
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            null,
            Status.NEW,
            null,
            Timestamp.from(Instant.now()),
            null
    );

    public static final Inquiry INQUIRY_IN_PROGRESS = new Inquiry(
            null,
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("223e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("223e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            null,
            Status.IN_PROGRESS,
            null,
            Timestamp.valueOf("2025-05-25 12:42:18"),
            Timestamp.valueOf("2025-05-26 12:42:18")
    );

    public static final Inquiry INQUIRY_PAID = new Inquiry(
            null,
            UUID.fromString("323e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("323e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("323e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            null,
            Status.PAID,
            null,
            Timestamp.valueOf("2025-10-20 12:42:18"),
            Timestamp.valueOf("2025-10-25 12:42:18")
    );

    public static final int TEST_LIMIT = 10;
}
