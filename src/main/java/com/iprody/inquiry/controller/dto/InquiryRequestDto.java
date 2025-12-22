package com.iprody.inquiry.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema
public record InquiryRequestDto(
        PaginationDto pagination,
        SortingDto sorting,
        InquiryFilterDto filter) {

    public InquiryRequestDto {
        if (pagination == null) {
            pagination = new PaginationDto(0, PaginationLimit.LIMIT_10);
        }
        if (pagination.limit() == null) {
            pagination = new PaginationDto(pagination().from(), PaginationLimit.LIMIT_10);
        }
    }

}
