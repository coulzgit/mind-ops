package com.mindops.ragservice.application.exception;

public final class AnswerGenerationException extends RuntimeException {
    public enum Reason {
        INVALID_REQUEST, CONTEXT_LIMIT_EXCEEDED, PROVIDER_FAILURE, INVALID_RESPONSE
    }

    private final Reason reason;

    public AnswerGenerationException(Reason reason) {
        super("RAG answer generation failed: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
