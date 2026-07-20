package io.github.weepwood.auditkit.core;

public enum AuditEventType {
    OPERATION,
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    LOGOUT,
    PERMISSION_DENIED,
    BUSINESS_ERROR,
    DATA_CHANGE,
    SLOW_REQUEST
}
