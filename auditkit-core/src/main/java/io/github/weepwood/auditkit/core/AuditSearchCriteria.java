package io.github.weepwood.auditkit.core;

import java.time.Instant;

public record AuditSearchCriteria(
        Instant from,
        Instant to,
        AuditEventType eventType,
        String actorId,
        String traceId,
        String resourceType,
        String resourceId,
        AuditOutcome outcome,
        int limit,
        int offset
) {
    public AuditSearchCriteria {
        limit = Math.max(1, Math.min(limit <= 0 ? 100 : limit, 10_000));
        offset = Math.max(0, offset);
    }

    public static AuditSearchCriteria recent(int limit) {
        return new AuditSearchCriteria(null, null, null, null, null, null, null, null, limit, 0);
    }
}
