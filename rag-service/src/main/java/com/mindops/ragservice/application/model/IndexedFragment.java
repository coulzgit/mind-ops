package com.mindops.ragservice.application.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record IndexedFragment(String id, String text, String sourceId, String version,
                              LocalDate sourceDate, String environment, String service,
                              List<String> roles, String sha256, int startCodePoint,
                              int endCodePoint, Instant ingestedAt, float[] embedding) {
    public IndexedFragment {
        Objects.requireNonNull(id);
        Objects.requireNonNull(text);
        Objects.requireNonNull(sourceId);
        Objects.requireNonNull(version);
        Objects.requireNonNull(environment);
        Objects.requireNonNull(service);
        roles = List.copyOf(Objects.requireNonNull(roles));
        Objects.requireNonNull(sha256);
        Objects.requireNonNull(ingestedAt);
        Objects.requireNonNull(embedding);
    }
}
