package com.iprody.inquiry.config;

import com.iprody.inquiry.config.util.TraceIdHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class TraceIdLogFilter extends OncePerRequestFilter {

    @Value("${app.trace-id.header}")
    private String traceIdHeader;

    @Override
    protected void doFilterInternal(final HttpServletRequest request,
                                    final HttpServletResponse response,
                                    final FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String traceId = extractOrGenerateTraceId(request);
            TraceIdHandler.setTraceId(traceId);
            filterChain.doFilter(request, response);
        } finally {
            TraceIdHandler.removeTraceId();
        }
    }

    private String extractOrGenerateTraceId(final HttpServletRequest request) {
        String traceId = request.getHeader(traceIdHeader);
        if (StringUtils.isBlank(traceId)) {
            traceId = TraceIdHandler.generateTraceId();
        }
        return traceId;
    }

}
