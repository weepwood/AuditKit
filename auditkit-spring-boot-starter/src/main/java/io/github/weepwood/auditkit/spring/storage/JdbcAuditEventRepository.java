package io.github.weepwood.auditkit.spring.storage;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import io.github.weepwood.auditkit.core.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

public class JdbcAuditEventRepository implements AuditEventRepository {
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final String table;
    private final RowMapper<AuditEvent> mapper = this::map;

    public JdbcAuditEventRepository(JdbcTemplate jdbc, ObjectMapper objectMapper, String tableName) {
        if (!tableName.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Invalid audit table name");
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.table = tableName;
    }

    @Override
    public void save(AuditEvent e) {
        String sql = "INSERT INTO " + table + " (id, occurred_at, event_type, action, actor_id, actor_name, source_ip, " +
                "http_method, request_path, resource_type, resource_id, outcome, error_code, message, trace_id, duration_ms, " +
                "before_value, after_value, metadata, created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        jdbc.update(sql, e.id(), Timestamp.from(e.occurredAt()), e.eventType().name(), e.action(), e.actorId(), e.actorName(),
                e.sourceIp(), e.httpMethod(), e.requestPath(), e.resourceType(), e.resourceId(), e.outcome().name(),
                e.errorCode(), e.message(), e.traceId(), e.durationMs(), e.beforeValue(), e.afterValue(), json(e.metadata()),
                Timestamp.from(Instant.now()));
    }

    @Override
    public Optional<AuditEvent> findById(String id) {
        return jdbc.query("SELECT * FROM " + table + " WHERE id = ?", mapper, id).stream().findFirst();
    }

    @Override
    public List<AuditEvent> search(AuditSearchCriteria c) {
        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(table).append(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        append(sql, args, "occurred_at >= ?", c.from() == null ? null : Timestamp.from(c.from()));
        append(sql, args, "occurred_at <= ?", c.to() == null ? null : Timestamp.from(c.to()));
        append(sql, args, "event_type = ?", c.eventType() == null ? null : c.eventType().name());
        append(sql, args, "actor_id = ?", c.actorId());
        append(sql, args, "trace_id = ?", c.traceId());
        append(sql, args, "resource_type = ?", c.resourceType());
        append(sql, args, "resource_id = ?", c.resourceId());
        append(sql, args, "outcome = ?", c.outcome() == null ? null : c.outcome().name());
        sql.append(" ORDER BY occurred_at DESC LIMIT ? OFFSET ?");
        args.add(c.limit());
        args.add(c.offset());
        return jdbc.query(sql.toString(), mapper, args.toArray());
    }

    @Override
    public List<AuditEvent> findBefore(Instant cutoff, int limit) {
        return jdbc.query("SELECT * FROM " + table + " WHERE occurred_at < ? ORDER BY occurred_at ASC LIMIT ?",
                mapper, Timestamp.from(cutoff), Math.max(1, limit));
    }

    @Override
    public long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public int deleteByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        StringJoiner placeholders = new StringJoiner(",");
        ids.forEach(ignored -> placeholders.add("?"));
        return jdbc.update("DELETE FROM " + table + " WHERE id IN (" + placeholders + ")", ids.toArray());
    }

    private void append(StringBuilder sql, List<Object> args, String clause, Object value) {
        if (value != null && (!(value instanceof String s) || !s.isBlank())) {
            sql.append(" AND ").append(clause);
            args.add(value);
        }
    }

    private AuditEvent map(ResultSet rs, int rowNum) throws SQLException {
        Long duration = rs.getObject("duration_ms") == null ? null : rs.getLong("duration_ms");
        return new AuditEvent(
                rs.getString("id"), rs.getTimestamp("occurred_at").toInstant(),
                AuditEventType.valueOf(rs.getString("event_type")), rs.getString("action"),
                rs.getString("actor_id"), rs.getString("actor_name"), rs.getString("source_ip"),
                rs.getString("http_method"), rs.getString("request_path"), rs.getString("resource_type"),
                rs.getString("resource_id"), AuditOutcome.valueOf(rs.getString("outcome")),
                rs.getString("error_code"), rs.getString("message"), rs.getString("trace_id"), duration,
                rs.getString("before_value"), rs.getString("after_value"), parseMap(rs.getString("metadata")));
    }

    private String json(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (JacksonException ex) { throw new IllegalArgumentException("Cannot serialize audit metadata", ex); }
    }

    private Map<String, Object> parseMap(String value) {
        if (value == null || value.isBlank()) return Map.of();
        try { return objectMapper.readValue(value, new TypeReference<>() {}); }
        catch (JacksonException ex) { return Map.of("_raw", value); }
    }
}
