package com.logops.logservice.application.port.out;

import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.TicketPublication;

import java.util.Optional;

public interface BacklogTicketPublisherPort {
    Optional<TicketPublication> findPublished(LogEventId eventId);

    TicketPublication publish(IncidentTicketProposal proposal)
            throws TicketPublicationException;
}
