package com.logops.logservice.domain.model;

import java.util.UUID;

public record LogEventId(UUID value) {
    public LogEventId {
        if (value == null) {
            throw new IllegalArgumentException("value is required");
        }
    }

    public static LogEventId newId() {
        return new LogEventId(UUID.randomUUID());
    }

    public static LogEventId of(UUID value) {
        return new LogEventId(value);
    }
}
