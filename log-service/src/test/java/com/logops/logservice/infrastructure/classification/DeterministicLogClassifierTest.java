package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeterministicLogClassifierTest {

    private final DeterministicLogClassifier classifier = new DeterministicLogClassifier();

    @Test
    void classifiesSecurityFamily() {
        assertFamily(LogLevel.ERROR, "Authentication failed: access denied",
                "java.lang.SecurityException", IncidentFamily.SECURITY);
    }

    @Test
    void classifiesTimeoutFamily() {
        assertFamily(LogLevel.WARN, "Request timed out",
                "java.net.SocketTimeoutException", IncidentFamily.TIMEOUT);
    }

    @Test
    void classifiesConnectionFamily() {
        assertFamily(LogLevel.ERROR, "Connection refused",
                "java.net.ConnectException", IncidentFamily.CONNECTION);
    }

    @Test
    void classifiesDatabaseFamily() {
        assertFamily(LogLevel.ERROR, "Postgres SQL failed",
                "org.postgresql.jdbc.PSQLException", IncidentFamily.DATABASE);
    }

    @Test
    void classifiesResourceFamily() {
        assertFamily(LogLevel.FATAL, "Out of memory",
                "No space left on device", IncidentFamily.RESOURCE);
    }

    @Test
    void classifiesApplicationFamily() {
        assertFamily(LogLevel.ERROR, "Payment processing failed",
                "IllegalStateException", IncidentFamily.APPLICATION);
    }

    @Test
    void classifiesUnknownFamilyWithoutRuleMatch() {
        assertFamily(LogLevel.INFO, "Application started",
                null, IncidentFamily.UNKNOWN);
    }

    @Test
    void mapsSeverityFromLogLevel() {
        assertSeverity(LogLevel.FATAL, IncidentSeverity.CRITICAL);
        assertSeverity(LogLevel.ERROR, IncidentSeverity.HIGH);
        assertSeverity(LogLevel.WARN, IncidentSeverity.MEDIUM);
        assertSeverity(LogLevel.INFO, IncidentSeverity.LOW);
        assertSeverity(LogLevel.DEBUG, IncidentSeverity.LOW);
        assertSeverity(LogLevel.TRACE, IncidentSeverity.LOW);
    }

    private void assertFamily(
            LogLevel level,
            String message,
            String stackTrace,
            IncidentFamily family) {
        LogEvent event = event(level, message, stackTrace);

        LogAnalysis analysis = classifier.classify(event);

        assertEquals(event.id(), analysis.eventId());
        assertEquals(level, analysis.level());
        assertEquals(family, analysis.family());
    }

    private void assertSeverity(LogLevel level, IncidentSeverity severity) {
        LogAnalysis analysis = classifier.classify(event(level, "Application started", null));
        assertEquals(severity, analysis.severity());
    }

    private LogEvent event(LogLevel level, String message, String stackTrace) {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("server"),
                new LogEnvironment("test"),
                Instant.parse("2026-12-04T10:00:00Z"),
                level,
                "api",
                Optional.empty(),
                message,
                Optional.ofNullable(stackTrace),
                Map.of());
    }
}
