package com.mindops.ragservice.application.model;

import java.util.Objects;

public record AnswerCitation(String id, SourceReference source) {
    public AnswerCitation {
        Objects.requireNonNull(id);
        Objects.requireNonNull(source);
    }
}
