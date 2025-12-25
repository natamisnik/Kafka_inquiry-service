package com.iprody.inquiry.controller.exception;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema
public record ErrorDto(String message) {
}
