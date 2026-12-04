package com.logops.logservice.domain.model;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.TicketProposalStatus;

import java.time.Instant;
import java.util.List;

public record IncidentTicketProposal(
        IncidentTicketProposalId id,
        LogEventId eventId,
        String summary,
        List<String> evidence,
        IncidentSeverity severity,
        String recommendation,
        IncidentFamily family,
        TicketProposalStatus status,
        Instant createdAt) {

    public IncidentTicketProposal {
        if (id == null) {
            throw new IllegalArgumentException("id is required");
        }
        if (eventId == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        summary = requiredText(summary, "summary");
        if (evidence == null || evidence.isEmpty()) {
            throw new IllegalArgumentException("evidence is required");
        }
        evidence = List.copyOf(evidence);
        if (severity == null) {
            throw new IllegalArgumentException("severity is required");
        }
        recommendation = requiredText(recommendation, "recommendation");
        if (family == null) {
            throw new IllegalArgumentException("family is required");
        }
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("createdAt is required");
        }
    }

    private static String requiredText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value.trim();
    }

    public IncidentTicketProposal withStatus(TicketProposalStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("status is required");
        }
        return new IncidentTicketProposal(
                id,
                eventId,
                summary,
                evidence,
                severity,
                recommendation,
                family,
                newStatus,
                createdAt);
    }
}
