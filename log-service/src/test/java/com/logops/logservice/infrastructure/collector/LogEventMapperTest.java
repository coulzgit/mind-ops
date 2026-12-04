package com.logops.logservice.infrastructure.collector;

import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogEventMapperTest {

    private final LogEventMapper mapper = new LogEventMapper();

    @Test
    void mapsValidHttpRecordToDomainEvent() {
        RawLogRecord record = new RawLogRecord(
                "server-01",
                "production",
                "2026-12-04T12:00:00Z",
                "error",
                "checkout-api",
                "trace-123",
                "Connection refused",
                "java.net.ConnectException",
                Map.of("host", "host-01"));

        LogEvent event = mapper.map(record);

        assertEquals("server-01", event.source().value());
        assertEquals("production", event.environment().value());
        assertEquals(LogLevel.ERROR, event.level());
        assertEquals("trace-123", event.correlationId().orElseThrow());
        assertEquals("host-01", event.metadata().get("host"));
    }

    @Test
    void rejectsMissingRequiredField() {
        RawLogRecord record = new RawLogRecord(
                null, "test", "2026-12-04T12:00:00Z",
                "INFO", "api", null, "started", null, Map.of());

        LogCollectionException failure =
                assertThrows(LogCollectionException.class, () -> mapper.map(record));

        assertTrue(failure.getMessage().contains("source"));
    }

    @Test
    void rejectsInvalidInstant() {
        RawLogRecord record = new RawLogRecord(
                "server", "test", "not-an-instant",
                "INFO", "api", null, "started", null, Map.of());

        LogCollectionException failure =
                assertThrows(LogCollectionException.class, () -> mapper.map(record));

        assertTrue(failure.getMessage().contains("ISO-8601"));
    }

    @Test
    void rejectsInvalidLevel() {
        RawLogRecord record = validRecord();
        RawLogRecord invalid = new RawLogRecord(
                record.source(), record.environment(), record.occurredAt(),
                "EMERGENT", record.service(), record.correlationId(),
                record.message(), record.stackTrace(), record.metadata());

        LogCollectionException failure =
                assertThrows(LogCollectionException.class, () -> mapper.map(invalid));

        assertTrue(failure.getMessage().contains("level"));
    }

    @Test
    void rejectsInvalidMetadata() {
        Map<String, String> invalidMetadata = new HashMap<>();
        invalidMetadata.put("host", null);
        RawLogRecord record = new RawLogRecord(
                "server", "test", "2026-12-04T12:00:00Z",
                "INFO", "api", null, "started", null,
                invalidMetadata);

        LogCollectionException failure =
                assertThrows(LogCollectionException.class, () -> mapper.map(record));

        assertTrue(failure.getMessage() != null);
    }

    private RawLogRecord validRecord() {
        return new RawLogRecord(
                "server", "test", "2026-12-04T12:00:00Z",
                "INFO", "api", null, "started", null, Map.of());
    }
}
