package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.BacklogTicketPublisherPort;
import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.application.port.out.TicketPublicationUncertainException;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.TicketPublication;
import com.logops.logservice.infrastructure.ticketpublication.TicketPublicationStore;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JiraCloudPublisher implements BacklogTicketPublisherPort {
    private final TicketPublicationStore store;
    private final JiraGateway jira;
    private final JiraCloudSettings settings;

    JiraCloudPublisher(JiraCloudSettings settings, TicketPublicationStore store, JiraGateway jira) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.store = Objects.requireNonNull(store, "store");
        this.jira = Objects.requireNonNull(jira, "jira");
    }

    @Override
    public Optional<TicketPublication> findPublished(LogEventId eventId) {
        return store.find(eventId.value()).map(reservation -> resolve(eventId, reservation));
    }

    @Override
    public TicketPublication publish(IncidentTicketProposal proposal) {
        settings.priority(proposal.severity());
        var eventId = proposal.eventId();
        var marker = "mindops-" + UUID.randomUUID().toString().replace("-", "");
        if (!store.reserve(eventId.value(), marker)) {
            return findPublished(eventId)
                    .orElseThrow(() -> new TicketPublicationException("Jira publication state is unavailable"));
        }
        try {
            String key = jira.create(marker, proposal.severity());
            store.complete(eventId.value(), marker, key);
            return new TicketPublication(key);
        } catch (TicketPublicationException exception) {
            throw new TicketPublicationUncertainException("Jira publication outcome remains uncertain");
        }
    }

    private TicketPublication resolve(LogEventId eventId, TicketPublicationStore.Reservation reservation) {
        if (reservation.externalReference() != null) {
            return new TicketPublication(reservation.externalReference());
        }
        try {
            String key = jira.findByMarker(reservation.marker()).orElseThrow(
                    () -> new TicketPublicationUncertainException("Jira publication outcome remains uncertain"));
            store.complete(eventId.value(), reservation.marker(), key);
            return new TicketPublication(key);
        } catch (TicketPublicationException exception) {
            throw new TicketPublicationUncertainException("Jira publication outcome remains uncertain");
        }
    }
}
