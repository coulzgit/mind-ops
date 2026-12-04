package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.application.port.out.LogClassifier;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

import java.util.Locale;

public class DeterministicLogClassifier implements LogClassifier {

    @Override
    public LogAnalysis classify(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return new LogAnalysis(
                event.id(),
                event.level(),
                classifyFamily(event),
                classifySeverity(event.level()));
    }

    private IncidentFamily classifyFamily(LogEvent event) {
        String text = (event.message() + " " + event.stackTrace().orElse(""))
                .toLowerCase(Locale.ROOT);

        if (contains(text, "unauthorized", "forbidden", "authentication", "access denied")) {
            return IncidentFamily.SECURITY;
        }
        if (contains(text, "timeout", "timed out", "deadline exceeded")) {
            return IncidentFamily.TIMEOUT;
        }
        if (contains(text, "connection refused", "connection reset", "network", "connectexception")) {
            return IncidentFamily.CONNECTION;
        }
        if (contains(text, "outofmemory", "out of memory", "disk", "no space", "resource")) {
            return IncidentFamily.RESOURCE;
        }
        if (contains(text, "sql", "jdbc", "database", "postgres", "h2", "locked")) {
            return IncidentFamily.DATABASE;
        }
        if (contains(text, "exception", "error", "failed", "failure")) {
            return IncidentFamily.APPLICATION;
        }
        return IncidentFamily.UNKNOWN;
    }

    private boolean contains(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }

    private IncidentSeverity classifySeverity(LogLevel level) {
        return switch (level) {
            case FATAL -> IncidentSeverity.CRITICAL;
            case ERROR -> IncidentSeverity.HIGH;
            case WARN -> IncidentSeverity.MEDIUM;
            case INFO, DEBUG, TRACE -> IncidentSeverity.LOW;
        };
    }
}
