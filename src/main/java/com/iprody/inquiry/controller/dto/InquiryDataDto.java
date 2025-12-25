package com.iprody.inquiry.controller.dto;

import com.iprody.inquiry.service.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema
public record InquiryDataDto(@NotNull(message = "can not be null") UUID productRefId,
                             @NotNull(message = "can not be null") UUID managerRefId,
                             @NotNull(message = "can not be null") UUID customerRefId,
                             @NotNull(message = "can not be null") String source,
                             Status status,
                             String comment,
                             String note) {
}
