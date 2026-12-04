package com.logops.logservice.domain.service;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.IncidentTicketProposal;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncidentTicketProposalFactoryTest {

    private final IncidentTicketProposalFactory factory =
            new IncidentTicketProposalFactory();

    @Test
    void createsTraceableProposal() {
        LogEvent event = event();
        LogAnalysis analysis = new LogAnalysis(
                event.id(), LogLevel.ERROR,
                IncidentFamily.APPLICATION, IncidentSeverity.HIGH);

        IncidentTicketProposal proposal = factory.create(
                event, analysis, Instant.parse("2026-12-04T12:00:00Z"));

        assertEquals(event.id(), proposal.eventId());
        assertEquals(IncidentSeverity.HIGH, proposal.severity());
        assertTrue(proposal.evidence().stream()
                .anyMatch(value -> value.contains("correlation=trace-123")));
    }

    @Test
    void rejectsDifferentIdentifiers() {
        LogEvent event = event();
        LogAnalysis analysis = new LogAnalysis(
                LogEventId.newId(), LogLevel.ERROR,
                IncidentFamily.APPLICATION, IncidentSeverity.HIGH);

        assertThrows(IllegalArgumentException.class,
                () -> factory.create(
                        event, analysis, Instant.parse("2026-12-04T12:00:00Z")));
    }

    private LogEvent event() {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("server"),
                new LogEnvironment("test"),
                Instant.parse("2026-12-04T12:00:00Z"),
                LogLevel.ERROR,
                "api",
                Optional.of("trace-123"),
                "Payment failed",
                Optional.of("IllegalStateException"),
                Map.of());
    }
}
