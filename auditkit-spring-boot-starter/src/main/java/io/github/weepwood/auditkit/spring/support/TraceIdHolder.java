package io.github.weepwood.auditkit.spring.support;

import org.slf4j.MDC;

public final class TraceIdHolder {
    public static final String MDC_KEY = "traceId";

    private TraceIdHolder() {}

    public static String current() {
        return MDC.get(MDC_KEY);
    }
}
