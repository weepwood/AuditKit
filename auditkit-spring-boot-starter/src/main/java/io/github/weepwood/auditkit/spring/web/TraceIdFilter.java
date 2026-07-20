package io.github.weepwood.auditkit.spring.web;

import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import io.github.weepwood.auditkit.spring.support.TraceIdHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;

public class TraceIdFilter extends OncePerRequestFilter {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern SAFE_TRACE_ID = Pattern.compile("[A-Za-z0-9._-]{8,128}");
    private final AuditKitProperties.Trace properties;

    public TraceIdFilter(AuditKitProperties properties) {
        this.properties = properties.getTrace();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = resolveTraceId(request);
        MDC.put(TraceIdHolder.MDC_KEY, traceId);
        response.setHeader(properties.getHeaderName(), traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(TraceIdHolder.MDC_KEY);
        }
    }

    private String resolveTraceId(HttpServletRequest request) {
        if (properties.isAcceptIncoming()) {
            String incoming = request.getHeader(properties.getHeaderName());
            if (incoming != null && SAFE_TRACE_ID.matcher(incoming).matches()) return incoming;
        }
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
