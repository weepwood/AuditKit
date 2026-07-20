CREATE TABLE IF NOT EXISTS audit_event (
    id VARCHAR(36) PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    action VARCHAR(200),
    actor_id VARCHAR(200),
    actor_name VARCHAR(500),
    source_ip VARCHAR(64),
    http_method VARCHAR(16),
    request_path VARCHAR(1000),
    resource_type VARCHAR(200),
    resource_id VARCHAR(500),
    outcome VARCHAR(20) NOT NULL,
    error_code VARCHAR(100),
    message VARCHAR(4000),
    trace_id VARCHAR(128),
    duration_ms BIGINT,
    before_value TEXT,
    after_value TEXT,
    metadata TEXT,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_audit_event_time ON audit_event(occurred_at);
CREATE INDEX IF NOT EXISTS idx_audit_event_trace ON audit_event(trace_id);
CREATE INDEX IF NOT EXISTS idx_audit_event_actor ON audit_event(actor_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_event_resource ON audit_event(resource_type, resource_id);
