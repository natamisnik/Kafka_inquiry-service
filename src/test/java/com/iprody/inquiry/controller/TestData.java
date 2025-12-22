package com.iprody.inquiry.controller;

import com.iprody.inquiry.controller.dto.InquiryDataDto;
import com.iprody.inquiry.controller.dto.InquiryDto;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;

import java.sql.Timestamp;
import java.util.UUID;

public class TestData {

    public static final Inquiry INQUIRY = new Inquiry(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174003"),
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

    public static final InquiryDto INQUIRY_DTO = new InquiryDto(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174003"),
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

    public static final InquiryDataDto INQUIRY_DATA_DTO = new InquiryDataDto(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("223e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("223e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            Status.IN_PROGRESS,
            null,
            null
    );
}
