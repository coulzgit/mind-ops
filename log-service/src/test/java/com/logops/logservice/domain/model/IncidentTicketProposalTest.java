package com.logops.logservice.domain.model;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncidentTicketProposalTest {

    @Test
    void createsProposalWithRequiredFields() {
        List<String> evidence = new ArrayList<>();
        evidence.add("event=event-123");
        IncidentTicketProposal proposal = proposal(evidence);

        assertEquals("Investigate incident", proposal.summary());
        assertEquals(IncidentSeverity.HIGH, proposal.severity());
        assertEquals(TicketProposalStatus.PROPOSED, proposal.status());
        evidence.clear();
        assertEquals(1, proposal.evidence().size());
    }

    @Test
    void rejectsMissingMandatoryFields() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidentTicketProposal(
                        null, LogEventId.newId(), "summary", List.of("message"),
                        IncidentSeverity.HIGH, "recommendation",
                        IncidentFamily.APPLICATION, TicketProposalStatus.PROPOSED,
                        Instant.now()));
        assertThrows(IllegalArgumentException.class,
                () -> new IncidentTicketProposal(
                        IncidentTicketProposalId.newId(), LogEventId.newId(), " ",
                        List.of("message"), IncidentSeverity.HIGH, "recommendation",
                        IncidentFamily.APPLICATION, TicketProposalStatus.PROPOSED,
                        Instant.now()));
        assertThrows(IllegalArgumentException.class,
                () -> new IncidentTicketProposal(
                        IncidentTicketProposalId.newId(), LogEventId.newId(), "summary",
                        List.of(), IncidentSeverity.HIGH, "recommendation",
                        IncidentFamily.APPLICATION, TicketProposalStatus.PROPOSED,
                        Instant.now()));
    }

    @Test
    void protectsEvidenceFromMutation() {
        IncidentTicketProposal proposal = proposal(new ArrayList<>(List.of("message=failed")));

        assertTrue(proposal.evidence().contains("message=failed"));
        assertThrows(UnsupportedOperationException.class,
                () -> proposal.evidence().add("new=evidence"));
    }

    @Test
    void createsStatusCopyAfterPublication() {
        IncidentTicketProposal proposed = proposal(new ArrayList<>(List.of("message=failed")));

        IncidentTicketProposal published =
                proposed.withStatus(TicketProposalStatus.PUBLISHED);

        assertEquals(TicketProposalStatus.PROPOSED, proposed.status());
        assertEquals(TicketProposalStatus.PUBLISHED, published.status());
        assertEquals(proposed.id(), published.id());
    }

    private IncidentTicketProposal proposal(List<String> evidence) {
        return new IncidentTicketProposal(
                IncidentTicketProposalId.newId(),
                LogEventId.newId(),
                "Investigate incident",
                evidence,
                IncidentSeverity.HIGH,
                "Validate the application logs",
                IncidentFamily.APPLICATION,
                TicketProposalStatus.PROPOSED,
                Instant.parse("2026-12-04T12:00:00Z"));
    }
}
