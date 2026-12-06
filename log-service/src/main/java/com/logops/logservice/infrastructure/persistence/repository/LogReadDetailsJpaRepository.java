package com.logops.logservice.infrastructure.persistence.repository;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.infrastructure.persistence.entity.LogAnalysisEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface LogReadDetailsJpaRepository extends JpaRepository<LogAnalysisEntity, UUID> {
    interface AnalysisView {
        LogLevel getLevel();
        IncidentFamily getFamily();
        IncidentSeverity getSeverity();
    }

    interface ProposalView {
        UUID getId();
        Instant getCreatedAt();
        IncidentFamily getFamily();
        IncidentSeverity getSeverity();
        TicketProposalStatus getStatus();
    }

    @Query("select a.level as level, a.family as family, a.severity as severity "
            + "from LogAnalysisEntity a where a.eventId = :id")
    Optional<AnalysisView> findAnalysis(@Param("id") UUID id);

    @Query("select p.id as id, p.createdAt as createdAt, p.family as family, "
            + "p.severity as severity, p.status as status from IncidentTicketProposalEntity p where p.eventId = :id")
    Optional<ProposalView> findProposal(@Param("id") UUID id);
}
