package com.logops.logservice.domain.model;

public record LogSource(String value) {
    public LogSource {
        value = normalizedRequired(value, "source");
    }

    private static String normalizedRequired(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value.trim();
    }
}
