package com.logops.logservice.infrastructure.persistence.repository;

import com.logops.logservice.infrastructure.persistence.entity.IncidentTicketProposalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataIncidentTicketProposalRepository
        extends JpaRepository<IncidentTicketProposalEntity, UUID> {
    Optional<IncidentTicketProposalEntity> findByEventId(UUID eventId);
}
