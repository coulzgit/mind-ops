package com.logops.logservice.application.port.out;

import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.IncidentTicketProposalId;
import com.logops.logservice.domain.model.LogEventId;

import java.util.Optional;

public interface IncidentTicketProposalRepositoryPort {
    IncidentTicketProposal save(IncidentTicketProposal proposal);

    Optional<IncidentTicketProposal> findById(IncidentTicketProposalId proposalId);

    Optional<IncidentTicketProposal> findByEventId(LogEventId eventId);
}
