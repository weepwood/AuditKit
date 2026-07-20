package io.github.weepwood.auditkit.spring.web;

import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import io.github.weepwood.auditkit.spring.slow.SlowRequestRecorder;
import io.github.weepwood.auditkit.spring.support.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class SlowRequestFilter extends OncePerRequestFilter {
    private final AuditKitProperties.SlowRequest properties;
    private final SlowRequestRecorder recorder;
    private final AuditEventPublisher publisher;
    private final AuditActorProvider actorProvider;
    private final MeterRegistry meterRegistry;

    public SlowRequestFilter(AuditKitProperties properties, SlowRequestRecorder recorder,
                             AuditEventPublisher publisher, AuditActorProvider actorProvider, MeterRegistry meterRegistry) {
        this.properties = properties.getSlowRequest();
        this.recorder = recorder;
        this.publisher = publisher;
        this.actorProvider = actorProvider;
        this.meterRegistry = meterRegistry;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long started = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
            Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String route = pattern == null ? "UNMATCHED" : pattern.toString();
            Timer.builder("auditkit.http.server")
                    .tag("method", request.getMethod())
                    .tag("route", route)
                    .tag("status", String.valueOf(response.getStatus()))
                    .register(meterRegistry)
                    .record(durationMs, TimeUnit.MILLISECONDS);
            if (durationMs >= properties.getThreshold().toMillis()) {
                recorder.record(request.getMethod(), route, durationMs);
                publisher.publish(AuditEvent.builder(AuditEventType.SLOW_REQUEST, "slow-http-request")
                        .actor(actorProvider.currentActor())
                        .sourceIp(HttpRequestContext.clientIp(request))
                        .http(request.getMethod(), request.getRequestURI())
                        .traceId(TraceIdHolder.current())
                        .durationMs(durationMs)
                        .metadata(java.util.Map.of("route", route, "status", response.getStatus()))
                        .build());
            }
        }
    }
}
