package com.iprody.inquiry.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema
public record PaginationDto(int from, PaginationLimit limit) {

}
