package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.in.IngestLogEventPort;
import com.logops.logservice.application.port.out.LogEventRepositoryPort;
import com.logops.logservice.domain.model.LogEvent;

public class IngestLogEventUseCase implements IngestLogEventPort {
    private final LogEventRepositoryPort repository;

    public IngestLogEventUseCase(LogEventRepositoryPort repository) {
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.repository = repository;
    }

    @Override
    public LogEvent ingest(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return repository.save(event);
    }
}
