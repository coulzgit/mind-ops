package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.port.out.LogAnalysisRepositoryPort;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.infrastructure.persistence.mapper.PersistenceMapper;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataLogAnalysisRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaLogAnalysisRepository implements LogAnalysisRepositoryPort {
    private final SpringDataLogAnalysisRepository repository;

    public JpaLogAnalysisRepository(SpringDataLogAnalysisRepository repository) {
        this.repository = repository;
    }

    @Override
    public LogAnalysis save(LogAnalysis analysis) {
        if (analysis == null) {
            throw new IllegalArgumentException("analysis is required");
        }
        return PersistenceMapper.toDomain(
                repository.save(PersistenceMapper.toEntity(analysis)));
    }

    @Override
    public Optional<LogAnalysis> findByEventId(LogEventId eventId) {
        if (eventId == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        return repository.findById(eventId.value())
                .map(PersistenceMapper::toDomain);
    }
}
