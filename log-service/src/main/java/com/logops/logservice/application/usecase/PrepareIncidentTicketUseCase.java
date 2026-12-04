package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.BacklogTicketPublisher;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.TicketPreparationStatus;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.TicketPublication;
import com.logops.logservice.domain.service.IncidentTicketProposalFactory;

import java.time.Instant;
import java.util.Optional;

public class PrepareIncidentTicketUseCase {
    private final BacklogTicketPublisher publisher;
    private final IncidentTicketProposalFactory proposalFactory;

    public PrepareIncidentTicketUseCase(BacklogTicketPublisher publisher) {
        this(publisher, new IncidentTicketProposalFactory());
    }

    PrepareIncidentTicketUseCase(
            BacklogTicketPublisher publisher,
            IncidentTicketProposalFactory proposalFactory) {
        if (publisher == null) {
            throw new IllegalArgumentException("publisher is required");
        }
        if (proposalFactory == null) {
            throw new IllegalArgumentException("proposalFactory is required");
        }
        this.publisher = publisher;
        this.proposalFactory = proposalFactory;
    }

    public TicketPreparationResult prepare(LogEvent event, LogAnalysis analysis) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        if (analysis == null) {
            throw new IllegalArgumentException("analysis is required");
        }
        if (!event.id().equals(analysis.eventId())) {
            throw new IllegalArgumentException("event and analysis identifiers differ");
        }
        if (analysis.severity() != IncidentSeverity.HIGH
                && analysis.severity() != IncidentSeverity.CRITICAL) {
            return TicketPreparationResult.rejected(
                    TicketPreparationStatus.REJECTED_LOW_SEVERITY);
        }

        Optional<TicketPublication> existing = publisher.findPublished(event.id());
        if (existing.isPresent()) {
            return TicketPreparationResult.alreadyPublished(existing.orElseThrow());
        }

        IncidentTicketProposal proposal =
                proposalFactory.create(event, analysis, Instant.now());
        TicketPublication publication = publisher.publish(proposal);
        return TicketPreparationResult.published(
                proposal.withStatus(TicketProposalStatus.PUBLISHED),
                publication);
    }

    public record TicketPreparationResult(
            TicketPreparationStatus status,
            IncidentTicketProposal proposal,
            TicketPublication publication) {

        public static TicketPreparationResult rejected(TicketPreparationStatus status) {
            return new TicketPreparationResult(status, null, null);
        }

        public static TicketPreparationResult alreadyPublished(
                TicketPublication publication) {
            return new TicketPreparationResult(
                    TicketPreparationStatus.ALREADY_PUBLISHED, null, publication);
        }

        public static TicketPreparationResult published(
                IncidentTicketProposal proposal,
                TicketPublication publication) {
            return new TicketPreparationResult(
                    TicketPreparationStatus.PUBLISHED, proposal, publication);
        }
    }
}
