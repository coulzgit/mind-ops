package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.port.out.LogEventRepositoryPort;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.infrastructure.persistence.mapper.PersistenceMapper;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataLogEventRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaLogEventRepository implements LogEventRepositoryPort {
    private final SpringDataLogEventRepository repository;

    public JpaLogEventRepository(SpringDataLogEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public LogEvent save(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return PersistenceMapper.toDomain(
                repository.save(PersistenceMapper.toEntity(event)));
    }

    @Override
    public Optional<LogEvent> findById(LogEventId eventId) {
        if (eventId == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        return repository.findById(eventId.value())
                .map(PersistenceMapper::toDomain);
    }
}
