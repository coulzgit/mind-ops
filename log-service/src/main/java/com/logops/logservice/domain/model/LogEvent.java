package com.logops.logservice.domain.model;

import com.logops.logservice.domain.enums.LogLevel;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record LogEvent(
        LogEventId id,
        LogSource source,
        LogEnvironment environment,
        Instant occurredAt,
        LogLevel level,
        String service,
        Optional<String> correlationId,
        String message,
        Optional<String> stackTrace,
        Map<String, String> metadata) {

    public LogEvent {
        if (id == null) {
            throw new IllegalArgumentException("id is required");
        }
        if (source == null) {
            throw new IllegalArgumentException("source is required");
        }
        if (environment == null) {
            throw new IllegalArgumentException("environment is required");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("occurredAt is required");
        }
        if (level == null) {
            throw new IllegalArgumentException("level is required");
        }
        service = requiredText(service, "service");
        correlationId = nullToEmpty(correlationId);
        if (correlationId.isPresent()) {
            correlationId = Optional.of(requiredText(correlationId.orElseThrow(), "correlationId"));
        }
        message = requiredText(message, "message");
        stackTrace = nullToEmpty(stackTrace);
        if (stackTrace.isPresent()) {
            stackTrace = Optional.of(requiredText(stackTrace.orElseThrow(), "stackTrace"));
        }
        metadata = immutableMetadata(metadata);
    }

    public static LogEvent create(
            LogSource source,
            LogEnvironment environment,
            Instant occurredAt,
            LogLevel level,
            String service,
            String correlationId,
            String message,
            String stackTrace,
            Map<String, String> metadata) {
        return new LogEvent(
                LogEventId.newId(),
                source,
                environment,
                occurredAt,
                level,
                service,
                Optional.ofNullable(correlationId),
                message,
                Optional.ofNullable(stackTrace),
                metadata);
    }

    private static String requiredText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value.trim();
    }

    private static Optional<String> nullToEmpty(Optional<String> value) {
        return value == null ? Optional.empty() : value.filter(text -> text != null && !text.isBlank());
    }

    private static Map<String, String> immutableMetadata(Map<String, String> metadata) {
        Map<String, String> source = metadata == null ? Map.of() : metadata;
        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : source.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                throw new IllegalArgumentException("metadata key is required");
            }
            if (entry.getValue() == null) {
                throw new IllegalArgumentException("metadata value is required for " + entry.getKey());
            }
            copy.put(entry.getKey().trim(), entry.getValue());
        }
        return Collections.unmodifiableMap(copy);
    }
}
