package com.mindops.ragservice.application.model;

import java.util.List;
import java.util.Objects;

public record AnswerResult(Status status, String answer, List<AnswerCitation> citations) {
    public enum Status {
        ANSWERED, REFUSED
    }

    public AnswerResult {
        Objects.requireNonNull(status);
        Objects.requireNonNull(answer);
        citations = List.copyOf(Objects.requireNonNull(citations));
        if (status == Status.REFUSED && !citations.isEmpty()) {
            throw new IllegalArgumentException("A refusal cannot include citations");
        }
    }
}
