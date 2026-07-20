package io.github.weepwood.auditkit.core;

@FunctionalInterface
public interface AuditEventPublisher {
    void publish(AuditEvent event);
}
