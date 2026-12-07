CREATE TABLE log_ticket_publications (
    provider VARCHAR(64) NOT NULL,
    destination VARCHAR(320) NOT NULL,
    event_id UUID NOT NULL,
    marker VARCHAR(64) NOT NULL UNIQUE,
    external_reference VARCHAR(128),
    PRIMARY KEY (provider, destination, event_id)
);
