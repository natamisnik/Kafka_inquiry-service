package com.iprody.inquiry.controller.dto;

import com.iprody.inquiry.service.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema
public record InquiryFilterDto(
        Status status,
        UUID customer,
        UUID manager,
        UUID product) {
}
