package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.BacklogTicketPublisherPort;
import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.TicketPublication;
import com.logops.logservice.infrastructure.ticketpublication.PostgresTicketPublicationStore;
import com.logops.logservice.infrastructure.ticketpublication.TicketPublicationStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Optional;
import java.util.UUID;

public final class JiraCloudPublisher implements BacklogTicketPublisherPort {
    private final TicketPublicationStore store;
    private final JiraGateway jira;
    private final JiraCloudSettings settings;

    public JiraCloudPublisher(JiraCloudSettings settings, JiraCredentials credentials,
            JdbcTemplate jdbc, PlatformTransactionManager transactions) {
        this(settings, new PostgresTicketPublicationStore(jdbc, transactions, "jira",
                        settings.instance().getHost() + "/" + settings.project()),
                new JiraCloudHttpGateway(settings, credentials));
    }

    JiraCloudPublisher(JiraCloudSettings settings, TicketPublicationStore store, JiraGateway jira) {
        this.settings = settings;
        this.store = store;
        this.jira = jira;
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
        String key = jira.create(marker, proposal.severity());
        store.complete(eventId.value(), marker, key);
        return new TicketPublication(key);
    }

    private TicketPublication resolve(LogEventId eventId, TicketPublicationStore.Reservation reservation) {
        if (reservation.externalReference() != null) {
            return new TicketPublication(reservation.externalReference());
        }
        String key = jira.findByMarker(reservation.marker()).orElseThrow(
                () -> new TicketPublicationException("Jira publication outcome remains uncertain"));
        store.complete(eventId.value(), reservation.marker(), key);
        return new TicketPublication(key);
    }
}
