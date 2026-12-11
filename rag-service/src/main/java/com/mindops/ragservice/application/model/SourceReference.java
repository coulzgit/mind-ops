package com.mindops.ragservice.application.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public record SourceReference(String sourceId, String sourceUri, String version, LocalDate sourceDate,
                              String sha256, int startCodePoint, int endCodePoint, Instant ingestedAt) {
    public SourceReference {
        Objects.requireNonNull(sourceId);
        Objects.requireNonNull(sourceUri);
        Objects.requireNonNull(version);
        Objects.requireNonNull(sha256);
        Objects.requireNonNull(ingestedAt);
        if (startCodePoint < 0 || endCodePoint < startCodePoint) {
            throw new IllegalArgumentException("Invalid source reference");
        }
    }
}
