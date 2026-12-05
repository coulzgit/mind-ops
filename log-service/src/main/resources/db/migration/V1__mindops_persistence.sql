CREATE TABLE log_events (
    id UUID PRIMARY KEY,
    source VARCHAR(255) NOT NULL,
    environment VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    level VARCHAR(20) NOT NULL,
    service VARCHAR(255) NOT NULL,
    correlation_id VARCHAR(255),
    message TEXT NOT NULL,
    stack_trace TEXT
);

CREATE TABLE log_event_metadata (
    event_id UUID NOT NULL,
    metadata_key VARCHAR(255) NOT NULL,
    metadata_value VARCHAR(1024) NOT NULL,
    PRIMARY KEY (event_id, metadata_key),
    CONSTRAINT fk_log_event_metadata_event
        FOREIGN KEY (event_id) REFERENCES log_events(id) ON DELETE CASCADE
);

CREATE TABLE log_analyses (
    event_id UUID PRIMARY KEY,
    level VARCHAR(20) NOT NULL,
    family VARCHAR(20) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    CONSTRAINT fk_log_analysis_event
        FOREIGN KEY (event_id) REFERENCES log_events(id) ON DELETE CASCADE
);

CREATE TABLE log_ticket_proposals (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    summary VARCHAR(1024) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    recommendation TEXT NOT NULL,
    family VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_log_ticket_proposals_event UNIQUE (event_id),
    CONSTRAINT fk_log_ticket_proposal_event
        FOREIGN KEY (event_id) REFERENCES log_events(id) ON DELETE CASCADE
);

CREATE TABLE log_ticket_proposal_evidence (
    proposal_id UUID NOT NULL,
    evidence_order INTEGER NOT NULL,
    evidence TEXT NOT NULL,
    PRIMARY KEY (proposal_id, evidence_order),
    CONSTRAINT fk_log_ticket_evidence_proposal
        FOREIGN KEY (proposal_id) REFERENCES log_ticket_proposals(id) ON DELETE CASCADE
);

CREATE INDEX idx_log_ticket_proposals_event_id
    ON log_ticket_proposals(event_id);
