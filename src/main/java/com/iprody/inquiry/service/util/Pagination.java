package com.iprody.inquiry.service.util;

public record Pagination(int from, int limit) {
    public static final int DEFAULT_LIMIT = 500;

    public Pagination(final int from, final int limit) {
        this.from = from;
        if (limit == 0) {
            this.limit = DEFAULT_LIMIT;
        } else {
            this.limit = limit;
        }
    }
}
