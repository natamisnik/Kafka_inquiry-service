package com.iprody.inquiry.controller.dto;

import com.iprody.inquiry.service.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema
public record InquiryDataDto(@NotNull UUID productRefId,
                             @NotNull UUID managerRefId,
                             @NotNull UUID customerRefId,
                             @NotNull String source,
                             Status status,
                             String comment,
                             String note) {
}
