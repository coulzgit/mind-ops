package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.port.out.IncidentTicketProposalRepositoryPort;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.IncidentTicketProposalId;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.infrastructure.persistence.mapper.PersistenceMapper;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataIncidentTicketProposalRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaIncidentTicketProposalRepository
        implements IncidentTicketProposalRepositoryPort {
    private final SpringDataIncidentTicketProposalRepository repository;

    public JpaIncidentTicketProposalRepository(
            SpringDataIncidentTicketProposalRepository repository) {
        this.repository = repository;
    }

    @Override
    public IncidentTicketProposal save(IncidentTicketProposal proposal) {
        if (proposal == null) {
            throw new IllegalArgumentException("proposal is required");
        }
        return PersistenceMapper.toDomain(
                repository.save(PersistenceMapper.toEntity(proposal)));
    }

    @Override
    public Optional<IncidentTicketProposal> findById(
            IncidentTicketProposalId proposalId) {
        if (proposalId == null) {
            throw new IllegalArgumentException("proposalId is required");
        }
        return repository.findById(proposalId.value())
                .map(PersistenceMapper::toDomain);
    }

    @Override
    public Optional<IncidentTicketProposal> findByEventId(LogEventId eventId) {
        if (eventId == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        return repository.findByEventId(eventId.value())
                .map(PersistenceMapper::toDomain);
    }
}
