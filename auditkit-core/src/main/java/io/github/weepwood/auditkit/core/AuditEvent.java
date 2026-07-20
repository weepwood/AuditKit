package io.github.weepwood.auditkit.core;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record AuditEvent(
        String id,
        Instant occurredAt,
        AuditEventType eventType,
        String action,
        String actorId,
        String actorName,
        String sourceIp,
        String httpMethod,
        String requestPath,
        String resourceType,
        String resourceId,
        AuditOutcome outcome,
        String errorCode,
        String message,
        String traceId,
        Long durationMs,
        String beforeValue,
        String afterValue,
        Map<String, Object> metadata
) {
    public AuditEvent {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(outcome, "outcome");
        id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        metadata = metadata == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
    }

    public static Builder builder(AuditEventType type, String action) {
        return new Builder(type, action);
    }

    public static final class Builder {
        private String id;
        private Instant occurredAt;
        private final AuditEventType eventType;
        private final String action;
        private String actorId;
        private String actorName;
        private String sourceIp;
        private String httpMethod;
        private String requestPath;
        private String resourceType;
        private String resourceId;
        private AuditOutcome outcome = AuditOutcome.SUCCESS;
        private String errorCode;
        private String message;
        private String traceId;
        private Long durationMs;
        private String beforeValue;
        private String afterValue;
        private Map<String, Object> metadata = Map.of();

        private Builder(AuditEventType eventType, String action) {
            this.eventType = eventType;
            this.action = action;
        }

        public Builder id(String value) { this.id = value; return this; }
        public Builder occurredAt(Instant value) { this.occurredAt = value; return this; }
        public Builder actor(AuditActor value) {
            if (value != null) { this.actorId = value.id(); this.actorName = value.name(); }
            return this;
        }
        public Builder sourceIp(String value) { this.sourceIp = value; return this; }
        public Builder http(String method, String path) { this.httpMethod = method; this.requestPath = path; return this; }
        public Builder resource(String type, String id) { this.resourceType = type; this.resourceId = id; return this; }
        public Builder outcome(AuditOutcome value) { this.outcome = value; return this; }
        public Builder error(String code, String value) { this.errorCode = code; this.message = value; return this; }
        public Builder message(String value) { this.message = value; return this; }
        public Builder traceId(String value) { this.traceId = value; return this; }
        public Builder durationMs(Long value) { this.durationMs = value; return this; }
        public Builder changes(String before, String after) { this.beforeValue = before; this.afterValue = after; return this; }
        public Builder metadata(Map<String, Object> value) { this.metadata = value; return this; }

        public AuditEvent build() {
            return new AuditEvent(id, occurredAt, eventType, action, actorId, actorName, sourceIp,
                    httpMethod, requestPath, resourceType, resourceId, outcome, errorCode, message,
                    traceId, durationMs, beforeValue, afterValue, metadata);
        }
    }
}
