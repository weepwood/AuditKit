package io.github.weepwood.auditkit.core;

public interface ErrorCode {
    String code();
    String message();
    int httpStatus();
}
