CREATE INDEX idx_log_events_scope_order
    ON log_events (environment, service, occurred_at DESC, id ASC);

CREATE INDEX idx_log_events_order
    ON log_events (occurred_at DESC, id ASC);
