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
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.EnumMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeterministicLogClassifierTest {

    private final DeterministicLogClassifier classifier =
            new DeterministicLogClassifier(defaultProperties());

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

    @Test
    void acceptsAdditionalConfiguredKeyword() {
        Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);
        rules.put(IncidentFamily.APPLICATION, List.of("payment gateway unavailable"));
        LogClassificationProperties properties = new LogClassificationProperties();
        properties.setRules(rules);

        LogAnalysis analysis = new DeterministicLogClassifier(properties)
                .classify(event(LogLevel.ERROR, "Payment Gateway Unavailable", null));

        assertEquals(IncidentFamily.APPLICATION, analysis.family());
    }

    @Test
    void ignoresBlankConfiguredTerms() {
        Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);
        rules.put(IncidentFamily.APPLICATION, List.of(" ", "failed"));
        LogClassificationProperties properties = new LogClassificationProperties();
        properties.setRules(rules);

        LogAnalysis analysis = new DeterministicLogClassifier(properties)
                .classify(event(LogLevel.ERROR, "Payment failed", null));

        assertEquals(IncidentFamily.APPLICATION, analysis.family());
    }

    @Test
    void honorsConfiguredFamilyPriority() {
        Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);
        rules.put(IncidentFamily.SECURITY, List.of("access denied"));
        rules.put(IncidentFamily.DATABASE, List.of("sql"));
        LogClassificationProperties properties = new LogClassificationProperties();
        properties.setRules(rules);
        properties.setPriority(List.of(
                IncidentFamily.DATABASE,
                IncidentFamily.SECURITY));

        LogAnalysis analysis = new DeterministicLogClassifier(properties)
                .classify(event(LogLevel.ERROR, "SQL access denied", null));

        assertEquals(IncidentFamily.DATABASE, analysis.family());
    }

    @Test
    void loadsAdditionalKeywordFromExternalSpringProperties() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(DeterministicLogClassificationConfiguration.class)
                .withPropertyValues(
                        "mindops.log-analysis.rules.SECURITY[0]=custom security term");

        contextRunner.run(context -> {
            DeterministicLogClassifier configured =
                    context.getBean(DeterministicLogClassifier.class);
            LogAnalysis analysis = configured.classify(
                    event(LogLevel.ERROR, "Custom Security Term detected", null));
            assertEquals(IncidentFamily.SECURITY, analysis.family());
        });
    }

    @Test
    void loadsConfiguredSeverityFromExternalSpringProperties() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(DeterministicLogClassificationConfiguration.class)
                .withPropertyValues(
                        "mindops.log-analysis.severities.ERROR=MEDIUM");

        contextRunner.run(context -> {
            LogAnalysis analysis = context.getBean(DeterministicLogClassifier.class)
                    .classify(event(LogLevel.ERROR, "Application started", null));
            assertEquals(IncidentSeverity.MEDIUM, analysis.severity());
        });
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

    private static LogClassificationProperties defaultProperties() {
        Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);
        rules.put(IncidentFamily.SECURITY,
                List.of("unauthorized", "forbidden", "authentication", "access denied"));
        rules.put(IncidentFamily.TIMEOUT,
                List.of("timeout", "timed out", "deadline exceeded"));
        rules.put(IncidentFamily.CONNECTION,
                List.of("connection refused", "connection reset", "network", "connectexception"));
        rules.put(IncidentFamily.RESOURCE,
                List.of("outofmemory", "out of memory", "disk", "no space", "resource"));
        rules.put(IncidentFamily.DATABASE,
                List.of("sql", "jdbc", "database", "postgres", "h2", "locked"));
        rules.put(IncidentFamily.APPLICATION,
                List.of("exception", "error", "failed", "failure"));
        LogClassificationProperties properties = new LogClassificationProperties();
        properties.setRules(rules);
        return properties;
    }
}
