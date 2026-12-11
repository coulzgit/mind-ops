package com.mindops.ragservice.application.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public record FragmentSearchMatch(String fragmentId, String text, String sourceId, String sourceVersion,
                                  LocalDate sourceDate, String sha256, int startCodePoint, int endCodePoint,
                                  Instant ingestedAt, double similarity) {
    public FragmentSearchMatch {
        Objects.requireNonNull(fragmentId);
        Objects.requireNonNull(text);
        Objects.requireNonNull(sourceId);
        Objects.requireNonNull(sourceVersion);
        Objects.requireNonNull(sha256);
        Objects.requireNonNull(ingestedAt);
        if (startCodePoint < 0 || endCodePoint < startCodePoint || !Double.isFinite(similarity)) {
            throw new IllegalArgumentException("Invalid fragment search result");
        }
    }
}
