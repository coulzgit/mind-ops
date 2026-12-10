package com.mindops.ragservice.application.exception;

public final class IngestionException extends RuntimeException {
    public enum Reason {
        UNKNOWN_SOURCE, ACCESS_DENIED, INVALID_DOCUMENT, SECRET_DETECTED, LIMIT_EXCEEDED
    }

    private final Reason reason;
    private final String sourceId;

    public IngestionException(Reason reason) {
        this(reason, null);
    }

    public IngestionException(Reason reason, String sourceId) {
        super("Ingestion rejected: " + reason + (sourceId == null ? "" : " [" + sourceId + "]"));
        if (sourceId != null && !sourceId.matches("[a-z0-9-]{1,80}")) {
            throw new IllegalArgumentException("Invalid source reference");
        }
        this.reason = reason;
        this.sourceId = sourceId;
    }

    public Reason reason() {
        return reason;
    }

    public String sourceId() {
        return sourceId;
    }
}
