package com.iprody.inquiry.config.util;

import org.slf4j.MDC;

import java.util.UUID;

public final class TraceIdHandler {

    private static final String MDC_KEY = "traceId";

    public static String generateTraceId() {
        return UUID.randomUUID().toString();
    }

    public static String getTraceId() {
       return MDC.get(MDC_KEY);
    }

    public static void setTraceId(final String traceId) {
        MDC.put(MDC_KEY, traceId);
    }

    public static void removeTraceId() {
        MDC.clear();
    }

}
