package com.logops.logservice.infrastructure.persistence.repository;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.infrastructure.persistence.entity.LogEventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface LogReadJpaRepository extends JpaRepository<LogEventEntity, UUID> {
    interface EventView {
        UUID getId();
        Instant getOccurredAt();
        LogLevel getLevel();
    }

    interface DetailView extends EventView {
        LogLevel getAnalysisLevel();
        IncidentFamily getAnalysisFamily();
        IncidentSeverity getAnalysisSeverity();
        UUID getProposalId();
        Instant getProposalCreatedAt();
        IncidentFamily getProposalFamily();
        IncidentSeverity getProposalSeverity();
        TicketProposalStatus getProposalStatus();
    }

    @Query(value = """
            select e.id as id, e.occurredAt as occurredAt, e.level as level
            from LogEventEntity e
            where (:allEnvironments = true or e.environment in :environments)
              and (:allServices = true or e.service in :services)
            order by e.occurredAt desc, e.id asc
            """,
            countQuery = """
            select count(e) from LogEventEntity e
            where (:allEnvironments = true or e.environment in :environments)
              and (:allServices = true or e.service in :services)
            """)
    Page<EventView> listAllowed(@Param("allEnvironments") boolean allEnvironments,
            @Param("environments") Set<String> environments, @Param("allServices") boolean allServices,
            @Param("services") Set<String> services, Pageable pageable);

    @Query("""
            select e.id as id, e.occurredAt as occurredAt, e.level as level,
                   a.level as analysisLevel, a.family as analysisFamily, a.severity as analysisSeverity,
                   p.id as proposalId, p.createdAt as proposalCreatedAt, p.family as proposalFamily,
                   p.severity as proposalSeverity, p.status as proposalStatus
            from LogEventEntity e
            left join LogAnalysisEntity a on a.eventId = e.id
            left join IncidentTicketProposalEntity p on p.eventId = e.id
            where e.id = :id
              and (:allEnvironments = true or e.environment in :environments)
              and (:allServices = true or e.service in :services)
            """)
    Optional<DetailView> findAllowed(@Param("id") UUID id,
            @Param("allEnvironments") boolean allEnvironments, @Param("environments") Set<String> environments,
            @Param("allServices") boolean allServices, @Param("services") Set<String> services);
}
