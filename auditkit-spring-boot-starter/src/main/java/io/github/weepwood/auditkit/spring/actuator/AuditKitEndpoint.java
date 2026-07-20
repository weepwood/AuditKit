package io.github.weepwood.auditkit.spring.actuator;

import io.github.weepwood.auditkit.core.AuditEventRepository;
import io.github.weepwood.auditkit.spring.slow.SlowRequestRecorder;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;

import java.time.Instant;
import java.util.Map;

@Endpoint(id = "auditkit")
public class AuditKitEndpoint {
    private final AuditEventRepository repository;
    private final SlowRequestRecorder slowRequestRecorder;

    public AuditKitEndpoint(AuditEventRepository repository, SlowRequestRecorder slowRequestRecorder) {
        this.repository = repository;
        this.slowRequestRecorder = slowRequestRecorder;
    }

    @ReadOperation
    public Map<String, Object> overview() {
        return Map.of(
                "timestamp", Instant.now(),
                "storedEvents", repository.count(),
                "slowRoutes", slowRequestRecorder.top(20)
        );
    }
}
