package io.github.weepwood.auditkit.core;

public record AuditActor(String id, String name) {
    public static AuditActor anonymous() {
        return new AuditActor(null, "anonymous");
    }
}
