package com.logops.logservice.domain.service;

import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.IncidentTicketProposalId;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class IncidentTicketProposalFactory {

    public IncidentTicketProposal create(
            LogEvent event,
            LogAnalysis analysis,
            Instant createdAt) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        if (analysis == null) {
            throw new IllegalArgumentException("analysis is required");
        }
        if (!event.id().equals(analysis.eventId())) {
            throw new IllegalArgumentException("event and analysis identifiers differ");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("createdAt is required");
        }

        List<String> evidence = new ArrayList<>();
        evidence.add("event=" + event.id().value());
        evidence.add("service=" + event.service());
        evidence.add("level=" + event.level());
        evidence.add("message=" + event.message());
        event.correlationId().ifPresent(value -> evidence.add("correlation=" + value));
        event.stackTrace().ifPresent(value -> evidence.add("stackTrace=" + value));

        return new IncidentTicketProposal(
                IncidentTicketProposalId.newId(),
                event.id(),
                "Incident " + analysis.family() + " on " + event.service(),
                List.copyOf(evidence),
                analysis.severity(),
                "Investigate the incident evidence and validate the recommended remediation.",
                analysis.family(),
                TicketProposalStatus.PROPOSED,
                createdAt);
    }
}
