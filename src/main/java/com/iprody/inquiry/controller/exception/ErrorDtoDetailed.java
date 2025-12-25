package com.iprody.inquiry.controller.exception;

import java.util.UUID;

public record ErrorDtoDetailed(String message, UUID guid) {
}
