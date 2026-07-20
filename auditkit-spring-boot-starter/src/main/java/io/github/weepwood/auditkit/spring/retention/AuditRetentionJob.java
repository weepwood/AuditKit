package io.github.weepwood.auditkit.spring.retention;

import io.github.weepwood.auditkit.core.AuditEvent;
import io.github.weepwood.auditkit.core.AuditEventRepository;
import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class AuditRetentionJob {
    private static final Logger log = LoggerFactory.getLogger(AuditRetentionJob.class);
    private final AuditEventRepository repository;
    private final AuditArchiveWriter archiveWriter;
    private final AuditKitProperties.Retention properties;
    private final MeterRegistry registry;

    public AuditRetentionJob(AuditEventRepository repository, AuditArchiveWriter archiveWriter,
                             AuditKitProperties properties, MeterRegistry registry) {
        this.repository = repository;
        this.archiveWriter = archiveWriter;
        this.properties = properties.getRetention();
        this.registry = registry;
    }

    @Scheduled(cron = "${auditkit.retention.cron:0 30 2 * * *}")
    public void run() {
        Instant cutoff = Instant.now().minus(Math.max(1, properties.getDays()), ChronoUnit.DAYS);
        int totalDeleted = 0;
        while (true) {
            List<AuditEvent> batch = repository.findBefore(cutoff, properties.getBatchSize());
            if (batch.isEmpty()) break;
            try {
                if (properties.isArchiveBeforeDelete()) {
                    var path = archiveWriter.write(properties.getArchiveDirectory(), batch);
                    log.info("Archived {} audit events to {}", batch.size(), path.toAbsolutePath());
                }
                int deleted = repository.deleteByIds(batch.stream().map(AuditEvent::id).toList());
                totalDeleted += deleted;
                if (deleted == 0) {
                    log.warn("Audit retention stopped because no rows were deleted");
                    break;
                }
            } catch (Exception ex) {
                registry.counter("auditkit.retention.failures").increment();
                log.error("Audit retention stopped; records were not deleted for failed archive batch", ex);
                break;
            }
            if (batch.size() < properties.getBatchSize()) break;
        }
        if (totalDeleted > 0) {
            registry.counter("auditkit.retention.deleted").increment(totalDeleted);
            log.info("Audit retention deleted {} records older than {}", totalDeleted, cutoff);
        }
    }
}
