package com.iprody.inquiry.config;

import com.iprody.inquiry.config.util.TraceIdHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class TraceIdRestTemplateInterceptor implements
        ClientHttpRequestInterceptor {

    @Value("${app.trace-id.header}")
    private String traceIdHeader;

    @Override
    public ClientHttpResponse intercept(
            final HttpRequest request,
            final byte[] body,
            final ClientHttpRequestExecution execution) throws IOException {
        var traceId = TraceIdHandler.getTraceId();
        if (traceId != null) {
            traceId = TraceIdHandler.generateTraceId();
        }
        request.getHeaders().add(traceIdHeader, traceId);
        return execution.execute(request, body);
    }
}
