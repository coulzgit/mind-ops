package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.BacklogTicketPublisher;
import com.logops.logservice.application.port.out.IncidentTicketProposalRepository;
import com.logops.logservice.application.port.out.TicketPublicationException;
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
    private final IncidentTicketProposalRepository proposalRepository;
    private final IncidentTicketProposalFactory proposalFactory;

    public PrepareIncidentTicketUseCase(
            BacklogTicketPublisher publisher,
            IncidentTicketProposalRepository proposalRepository) {
        this(publisher, proposalRepository, new IncidentTicketProposalFactory());
    }

    PrepareIncidentTicketUseCase(
            BacklogTicketPublisher publisher,
            IncidentTicketProposalRepository proposalRepository,
            IncidentTicketProposalFactory proposalFactory) {
        if (publisher == null) {
            throw new IllegalArgumentException("publisher is required");
        }
        if (proposalRepository == null) {
            throw new IllegalArgumentException("proposalRepository is required");
        }
        if (proposalFactory == null) {
            throw new IllegalArgumentException("proposalFactory is required");
        }
        this.publisher = publisher;
        this.proposalRepository = proposalRepository;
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

        IncidentTicketProposal proposal = proposalRepository.findByEventId(event.id())
                .orElseGet(() -> proposalFactory.create(event, analysis, Instant.now()))
                .withStatus(TicketProposalStatus.PROPOSED);
        proposalRepository.save(proposal);

        TicketPublication publication;
        try {
            publication = publisher.publish(proposal);
        } catch (TicketPublicationException exception) {
            proposalRepository.save(
                    proposal.withStatus(TicketProposalStatus.PUBLICATION_FAILED));
            throw exception;
        }
        IncidentTicketProposal publishedProposal =
                proposal.withStatus(TicketProposalStatus.PUBLISHED);
        proposalRepository.save(publishedProposal);
        return TicketPreparationResult.published(
                publishedProposal,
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
