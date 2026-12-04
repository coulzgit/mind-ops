package com.logops.logservice.domain.model;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class LogAnalysisTest {

    @Test
    void rejectsMissingReferences() {
        assertThrows(IllegalArgumentException.class,
                () -> new LogAnalysis(null, LogLevel.ERROR,
                        IncidentFamily.APPLICATION, IncidentSeverity.HIGH));
        assertThrows(IllegalArgumentException.class,
                () -> new LogAnalysis(LogEventId.newId(), null,
                        IncidentFamily.APPLICATION, IncidentSeverity.HIGH));
        assertThrows(IllegalArgumentException.class,
                () -> new LogAnalysis(LogEventId.newId(), LogLevel.ERROR,
                        null, IncidentSeverity.HIGH));
        assertThrows(IllegalArgumentException.class,
                () -> new LogAnalysis(LogEventId.newId(), LogLevel.ERROR,
                        IncidentFamily.APPLICATION, null));
    }
}
