package com.mindops.ragservice.application.exception;

public final class IndexException extends RuntimeException {
    public enum Reason {
        EMBEDDING_FAILED,
        STORAGE_FAILED
    }

    private final Reason reason;

    public IndexException(Reason reason) {
        super("Fragment index rejected: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
