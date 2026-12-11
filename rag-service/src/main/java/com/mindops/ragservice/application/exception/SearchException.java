package com.mindops.ragservice.application.exception;

public final class SearchException extends RuntimeException {
    public enum Reason {
        ACCESS_DENIED, DATA_NOT_APPROVED, CLOUD_SEARCH_DISABLED, INVALID_QUERY, QUERY_TOO_LONG,
        INVALID_LIMIT, INVALID_VECTOR, EMBEDDING_FAILED, STORAGE_FAILED, INDEX_INCONSISTENT, INVALID_RESPONSE
    }

    private final Reason reason;

    public SearchException(Reason reason) {
        super("Fragment search rejected: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
