package com.iprody.inquiry.controller.dto;

import com.iprody.inquiry.service.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema
public record InquiryUpdateDataDto(Status status, String comment,
                                   String note) {
}
