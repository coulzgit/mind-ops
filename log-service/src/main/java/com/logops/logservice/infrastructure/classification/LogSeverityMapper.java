package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;

import java.util.Map;

public class LogSeverityMapper {
    private final Map<LogLevel, IncidentSeverity> severities;

    public LogSeverityMapper(Map<LogLevel, IncidentSeverity> severities) {
        if (severities == null || severities.isEmpty()) {
            throw new IllegalArgumentException("severity mapping is required");
        }
        this.severities = Map.copyOf(severities);
    }

    public IncidentSeverity severityFor(LogLevel level) {
        if (level == null) {
            throw new IllegalArgumentException("level is required");
        }
        return severities.getOrDefault(level, IncidentSeverity.LOW);
    }
}
