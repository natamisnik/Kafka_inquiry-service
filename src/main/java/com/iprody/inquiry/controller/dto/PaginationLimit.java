package com.iprody.inquiry.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Schema
@AllArgsConstructor
@Getter
public enum PaginationLimit {

    LIMIT_10(10),
    LIMIT_25(25),
    LIMIT_50(50);

    private final int limitValue;

}
