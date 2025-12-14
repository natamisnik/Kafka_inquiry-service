package com.iprody.inquiry.service;

import com.iprody.inquiry.service.domain.Inquiry;
import java.util.UUID;

public class TestData {

    public static final Inquiry INQUIRY_CREATE = new Inquiry(
            null,
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            null,
            null,
            null,
            null,
            null
    );

    public static final Inquiry INQUIRY_UPDATE = new Inquiry(
            null,
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            null,
            null,
            null,
            null,
            null
    );

    public static final Inquiry INQUIRY_DB = new Inquiry(
            UUID.fromString("123e4567-e89b-12d3-a456-426614175000"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174001"),
            UUID.fromString("123e4567-e89b-12d3-a456-426614174002"),
            "Telegramm",
            null,
            null,
            null,
            null,
            null
    );
}
