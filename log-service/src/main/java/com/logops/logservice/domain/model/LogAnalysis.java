package com.logops.logservice.domain.model;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;

public record LogAnalysis(
        LogEventId eventId,
        LogLevel level,
        IncidentFamily family,
        IncidentSeverity severity) {

    public LogAnalysis {
        if (eventId == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        if (level == null) {
            throw new IllegalArgumentException("level is required");
        }
        if (family == null) {
            throw new IllegalArgumentException("family is required");
        }
        if (severity == null) {
            throw new IllegalArgumentException("severity is required");
        }
    }
}
