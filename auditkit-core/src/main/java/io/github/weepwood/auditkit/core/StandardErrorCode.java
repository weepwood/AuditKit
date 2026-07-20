package io.github.weepwood.auditkit.core;

public enum StandardErrorCode implements ErrorCode {
    INVALID_ARGUMENT("AK-400-001", "Invalid request argument", 400),
    UNAUTHENTICATED("AK-401-001", "Authentication required", 401),
    FORBIDDEN("AK-403-001", "Permission denied", 403),
    RESOURCE_NOT_FOUND("AK-404-001", "Resource not found", 404),
    CONFLICT("AK-409-001", "Resource conflict", 409),
    INTERNAL_ERROR("AK-500-001", "Internal server error", 500);

    private final String code;
    private final String message;
    private final int httpStatus;

    StandardErrorCode(String code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    @Override public String code() { return code; }
    @Override public String message() { return message; }
    @Override public int httpStatus() { return httpStatus; }
}
