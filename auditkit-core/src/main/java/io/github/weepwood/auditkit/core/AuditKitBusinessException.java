package io.github.weepwood.auditkit.core;

import java.util.Map;

public class AuditKitBusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final Map<String, Object> details;

    public AuditKitBusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.message(), Map.of());
    }

    public AuditKitBusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, Map.of());
    }

    public AuditKitBusinessException(ErrorCode errorCode, String message, Map<String, Object> details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public ErrorCode errorCode() { return errorCode; }
    public Map<String, Object> details() { return details; }
}
