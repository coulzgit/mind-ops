package com.logops.logservice.domain.model;

import com.logops.logservice.domain.enums.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogEventTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    @Test
    void createsValidEventWithRequiredAndOptionalFields() {
        LogEvent event = validEvent();

        assertEquals("server-01", event.source().value());
        assertEquals("production", event.environment().value());
        assertEquals(NOW, event.occurredAt());
        assertEquals(LogLevel.ERROR, event.level());
        assertEquals("checkout-api", event.service());
        assertEquals("trace-123", event.correlationId().orElseThrow());
        assertEquals("Connection refused", event.message());
        assertEquals("java.net.ConnectException", event.stackTrace().orElseThrow());
        assertEquals("host-01", event.metadata().get("host"));
    }

    @Test
    void rejectsMissingRequiredFields() {
        assertThrows(IllegalArgumentException.class,
                () -> new LogEvent(LogEventId.newId(), null, new LogEnvironment("test"), NOW,
                        LogLevel.INFO, "api", java.util.Optional.empty(), "message",
                        java.util.Optional.empty(), Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> validEventWithService(" "));
        assertThrows(IllegalArgumentException.class,
                () -> validEventWithMessage(""));
    }

    @Test
    void acceptsMissingOptionalFields() {
        LogEvent event = new LogEvent(
                LogEventId.of(UUID.fromString("2df9f7bd-81ff-4e9f-a64e-2fbb4d4a9e21")),
                new LogSource("application"),
                new LogEnvironment("test"),
                NOW,
                LogLevel.INFO,
                "api",
                java.util.Optional.empty(),
                "started",
                java.util.Optional.empty(),
                Map.of());

        assertTrue(event.correlationId().isEmpty());
        assertTrue(event.stackTrace().isEmpty());
        assertTrue(event.metadata().isEmpty());
    }

    @Test
    void normalizesRequiredTextAndBlankOptionalValues() {
        LogEvent event = new LogEvent(
                LogEventId.newId(),
                new LogSource("  server  "),
                new LogEnvironment("  production "),
                NOW,
                LogLevel.WARN,
                "  payments ",
                java.util.Optional.of("  "),
                "  timeout  ",
                java.util.Optional.of(" "),
                Map.of());

        assertEquals("server", event.source().value());
        assertEquals("production", event.environment().value());
        assertEquals("payments", event.service());
        assertFalse(event.correlationId().isPresent());
        assertEquals("timeout", event.message());
        assertFalse(event.stackTrace().isPresent());
    }

    @Test
    void copiesAndProtectsMetadata() {
        HashMap<String, String> source = new HashMap<>();
        source.put("host", "host-01");
        LogEvent event = LogEvent.create(
                new LogSource("server"),
                new LogEnvironment("test"),
                NOW,
                LogLevel.DEBUG,
                "worker",
                null,
                "started",
                null,
                source);
        source.put("host", "changed");

        assertEquals("host-01", event.metadata().get("host"));
        assertThrows(UnsupportedOperationException.class,
                () -> event.metadata().put("new-key", "new-value"));
    }

    @Test
    void rejectsInvalidMetadata() {
        assertThrows(IllegalArgumentException.class,
                () -> LogEvent.create(
                        new LogSource("server"),
                        new LogEnvironment("test"),
                        NOW,
                        LogLevel.INFO,
                        "api",
                        null,
                        "message",
                        null,
                        Map.of(" ", "value")));
        assertThrows(IllegalArgumentException.class,
                () -> LogEvent.create(
                        new LogSource("server"),
                        new LogEnvironment("test"),
                        NOW,
                        LogLevel.INFO,
                        "api",
                        null,
                        "message",
                        null,
                        metadataWithNullValue()));
    }

    private static LogEvent validEvent() {
        return new LogEvent(
                LogEventId.of(UUID.fromString("c17bda47-3c1d-45c5-8fd1-20fe0ec4aef0")),
                new LogSource("server-01"),
                new LogEnvironment("production"),
                NOW,
                LogLevel.ERROR,
                "checkout-api",
                java.util.Optional.of("trace-123"),
                "Connection refused",
                java.util.Optional.of("java.net.ConnectException"),
                Map.of("host", "host-01"));
    }

    private static LogEvent validEventWithService(String service) {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("server"),
                new LogEnvironment("test"),
                NOW,
                LogLevel.INFO,
                service,
                java.util.Optional.empty(),
                "message",
                java.util.Optional.empty(),
                Map.of());
    }

    private static LogEvent validEventWithMessage(String message) {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("server"),
                new LogEnvironment("test"),
                NOW,
                LogLevel.INFO,
                "api",
                java.util.Optional.empty(),
                message,
                java.util.Optional.empty(),
                Map.of());
    }

    private static Map<String, String> metadataWithNullValue() {
        HashMap<String, String> metadata = new HashMap<>();
        metadata.put("host", null);
        return metadata;
    }
}
