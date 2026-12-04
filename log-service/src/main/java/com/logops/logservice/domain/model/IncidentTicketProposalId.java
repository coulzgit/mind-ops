package com.logops.logservice.domain.model;

import java.util.UUID;

public record IncidentTicketProposalId(UUID value) {
    public IncidentTicketProposalId {
        if (value == null) {
            throw new IllegalArgumentException("value is required");
        }
    }

    public static IncidentTicketProposalId newId() {
        return new IncidentTicketProposalId(UUID.randomUUID());
    }

    public static IncidentTicketProposalId of(UUID value) {
        return new IncidentTicketProposalId(value);
    }
}
