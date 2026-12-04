package com.logops.logservice.infrastructure.persistence.mapper;

import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.IncidentTicketProposalId;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import com.logops.logservice.infrastructure.persistence.entity.IncidentTicketProposalEntity;
import com.logops.logservice.infrastructure.persistence.entity.LogAnalysisEntity;
import com.logops.logservice.infrastructure.persistence.entity.LogEventEntity;

import java.util.Optional;

public class PersistenceMapper {

    private PersistenceMapper() {
    }

    public static LogEventEntity toEntity(LogEvent event) {
        return new LogEventEntity(
                event.id().value(),
                event.source().value(),
                event.environment().value(),
                event.occurredAt(),
                event.level(),
                event.service(),
                event.correlationId().orElse(null),
                event.message(),
                event.stackTrace().orElse(null),
                event.metadata());
    }

    public static LogEvent toDomain(LogEventEntity entity) {
        return new LogEvent(
                LogEventId.of(entity.getId()),
                new LogSource(entity.getSource()),
                new LogEnvironment(entity.getEnvironment()),
                entity.getOccurredAt(),
                entity.getLevel(),
                entity.getService(),
                Optional.ofNullable(entity.getCorrelationId()),
                entity.getMessage(),
                Optional.ofNullable(entity.getStackTrace()),
                entity.getMetadata());
    }

    public static LogAnalysisEntity toEntity(LogAnalysis analysis) {
        return new LogAnalysisEntity(
                analysis.eventId().value(),
                analysis.level(),
                analysis.family(),
                analysis.severity());
    }

    public static LogAnalysis toDomain(LogAnalysisEntity entity) {
        return new LogAnalysis(
                LogEventId.of(entity.getEventId()),
                entity.getLevel(),
                entity.getFamily(),
                entity.getSeverity());
    }

    public static IncidentTicketProposalEntity toEntity(
            IncidentTicketProposal proposal) {
        return new IncidentTicketProposalEntity(
                proposal.id().value(),
                proposal.eventId().value(),
                proposal.summary(),
                proposal.evidence(),
                proposal.severity(),
                proposal.recommendation(),
                proposal.family(),
                proposal.status(),
                proposal.createdAt());
    }

    public static IncidentTicketProposal toDomain(
            IncidentTicketProposalEntity entity) {
        return new IncidentTicketProposal(
                IncidentTicketProposalId.of(entity.getId()),
                LogEventId.of(entity.getEventId()),
                entity.getSummary(),
                entity.getEvidence(),
                entity.getSeverity(),
                entity.getRecommendation(),
                entity.getFamily(),
                entity.getStatus(),
                entity.getCreatedAt());
    }
}
