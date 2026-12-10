package com.mindops.ragservice.application.model;

import java.time.Instant;

public record Fragment(String id, String text, Source source, int startCodePoint, int endCodePoint,
                       Instant ingestedAt) {
}
