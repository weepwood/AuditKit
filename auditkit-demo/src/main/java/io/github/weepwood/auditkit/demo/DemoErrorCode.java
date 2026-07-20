package io.github.weepwood.auditkit.demo;

import io.github.weepwood.auditkit.core.ErrorCode;

public enum DemoErrorCode implements ErrorCode {
    ORDER_NOT_FOUND("DEMO-404-001", "Order not found", 404);

    private final String code;
    private final String message;
    private final int status;

    DemoErrorCode(String code, String message, int status) {
        this.code = code; this.message = message; this.status = status;
    }
    @Override public String code() { return code; }
    @Override public String message() { return message; }
    @Override public int httpStatus() { return status; }
}
