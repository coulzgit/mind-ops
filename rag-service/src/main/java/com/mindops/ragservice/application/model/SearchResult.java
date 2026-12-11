package com.mindops.ragservice.application.model;

import java.util.Objects;

public record SearchResult(String fragmentId, String text, SourceReference source, double similarity) {
    public SearchResult {
        Objects.requireNonNull(fragmentId);
        Objects.requireNonNull(text);
        Objects.requireNonNull(source);
        if (!Double.isFinite(similarity)) {
            throw new IllegalArgumentException("Invalid search similarity");
        }
    }
}
