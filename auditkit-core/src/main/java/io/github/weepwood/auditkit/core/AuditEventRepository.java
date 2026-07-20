package io.github.weepwood.auditkit.core;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuditEventRepository {
    void save(AuditEvent event);

    Optional<AuditEvent> findById(String id);

    List<AuditEvent> search(AuditSearchCriteria criteria);

    List<AuditEvent> findBefore(Instant cutoff, int limit);

    long count();

    int deleteByIds(List<String> ids);
}
