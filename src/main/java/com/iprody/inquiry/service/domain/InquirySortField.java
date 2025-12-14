package com.iprody.inquiry.service.domain;

public enum InquirySortField {
    STATUS("status"),
    CREATED_AT("createdAt"),;

    private final String value;

    InquirySortField(final String value) {
        this.value = value;
    }
    public String getValue() {
        return value;
    }
}
