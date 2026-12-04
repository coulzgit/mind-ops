package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogSeverityMapperTest {

    @Test
    void mapsConfiguredSeverity() {
        Map<LogLevel, IncidentSeverity> severities = new EnumMap<>(LogLevel.class);
        severities.put(LogLevel.ERROR, IncidentSeverity.MEDIUM);
        LogSeverityMapper mapper = new LogSeverityMapper(severities);

        assertEquals(IncidentSeverity.MEDIUM, mapper.severityFor(LogLevel.ERROR));
    }

    @Test
    void fallsBackToLowSeverityForUnconfiguredLevel() {
        LogSeverityMapper mapper = new LogSeverityMapper(
                Map.of(LogLevel.ERROR, IncidentSeverity.HIGH));

        assertEquals(IncidentSeverity.LOW, mapper.severityFor(LogLevel.WARN));
    }
}
