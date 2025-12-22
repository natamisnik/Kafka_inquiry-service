package com.iprody.inquiry.controller.dto;

import com.iprody.inquiry.service.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.sql.Timestamp;
import java.util.UUID;

@Schema
public record InquiryDto(
        UUID guid,
        @NotNull UUID productRefId,
        @NotNull UUID managerRefId,
        @NotNull UUID customerRefId,
        String source,
        String comment,
        Status status,
        String note,
        Timestamp createdAt,
        Timestamp updatedAt) {
}
