package com.iprody.inquiry.service.exception;

import lombok.Getter;

import java.util.UUID;

@Getter
public class NotFoundException extends RuntimeException {

    private final UUID guid;

    public NotFoundException(final String message, final UUID guid) {
        super(message);
        this.guid = guid;
    }
}
