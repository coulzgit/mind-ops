package com.logops.logservice.domain.model;

public record LogEnvironment(String value) {
    public LogEnvironment {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("environment is required");
        }
        value = value.trim();
    }
}
