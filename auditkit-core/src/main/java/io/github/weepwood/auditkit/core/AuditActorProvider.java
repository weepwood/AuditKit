package io.github.weepwood.auditkit.core;

@FunctionalInterface
public interface AuditActorProvider {
    AuditActor currentActor();
}
