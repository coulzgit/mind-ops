package com.logops.logservice.infrastructure.collector;

import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;

public class LogEventMapper {

    public LogEvent map(RawLogRecord record) {
        if (record == null) {
            throw new LogCollectionException("record is required");
        }
        Map<String, String> metadata = validateMetadata(record.metadata());
        try {
            return new LogEvent(
                    LogEventId.newId(),
                    new LogSource(required(record.source(), "source")),
                    new LogEnvironment(required(record.environment(), "environment")),
                    parseInstant(record.occurredAt()),
                    parseLevel(record.level()),
                    required(record.service(), "service"),
                    java.util.Optional.ofNullable(blankToNull(record.correlationId())),
                    required(record.message(), "message"),
                    java.util.Optional.ofNullable(blankToNull(record.stackTrace())),
                    metadata);
        } catch (IllegalArgumentException exception) {
            throw new LogCollectionException(
                    "invalid log event: " + exception.getMessage(),
                    exception);
        }
    }

    private Map<String, String> validateMetadata(Map<String, String> metadata) {
        if (metadata == null) {
            return Map.of();
        }
        for (Map.Entry<String, String> entry : metadata.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                throw new LogCollectionException("metadata key is required");
            }
            if (entry.getValue() == null) {
                throw new LogCollectionException(
                        "metadata value is required for " + entry.getKey());
            }
        }
        return Map.copyOf(metadata);
    }

    private String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new LogCollectionException(name + " is required");
        }
        return value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Instant parseInstant(String value) {
        String required = required(value, "occurredAt");
        try {
            return Instant.parse(required);
        } catch (DateTimeParseException exception) {
            throw new LogCollectionException(
                    "occurredAt must be an ISO-8601 instant",
                    exception);
        }
    }

    private LogLevel parseLevel(String value) {
        String required = required(value, "level");
        try {
            return LogLevel.valueOf(required.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new LogCollectionException(
                    "level must be one of TRACE, DEBUG, INFO, WARN, ERROR, FATAL",
                    exception);
        }
    }
}
