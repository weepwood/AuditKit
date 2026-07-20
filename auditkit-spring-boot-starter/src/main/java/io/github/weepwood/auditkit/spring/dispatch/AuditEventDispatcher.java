package io.github.weepwood.auditkit.spring.dispatch;

import io.github.weepwood.auditkit.core.AuditEvent;
import io.github.weepwood.auditkit.core.AuditEventPublisher;
import io.github.weepwood.auditkit.core.AuditEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;

public class AuditEventDispatcher implements AuditEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(AuditEventDispatcher.class);
    private final AuditEventRepository repository;
    private final TaskExecutor executor;
    private final boolean async;
    private final Counter stored;
    private final Counter failed;

    public AuditEventDispatcher(AuditEventRepository repository, TaskExecutor executor, boolean async, MeterRegistry registry) {
        this.repository = repository;
        this.executor = executor;
        this.async = async;
        this.stored = registry.counter("auditkit.events.stored");
        this.failed = registry.counter("auditkit.events.failed");
    }

    @Override
    public void publish(AuditEvent event) {
        Runnable task = () -> {
            try {
                repository.save(event);
                stored.increment();
            } catch (RuntimeException ex) {
                failed.increment();
                log.error("Failed to persist audit event id={} type={}", event.id(), event.eventType(), ex);
            }
        };
        if (async) {
            try {
                executor.execute(task);
            } catch (RuntimeException ex) {
                failed.increment();
                log.error("Audit queue rejected event id={}", event.id(), ex);
            }
        } else {
            task.run();
        }
    }
}
