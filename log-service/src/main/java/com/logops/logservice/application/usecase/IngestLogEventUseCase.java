package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.LogEventRepository;
import com.logops.logservice.domain.model.LogEvent;

public class IngestLogEventUseCase {
    private final LogEventRepository repository;

    public IngestLogEventUseCase(LogEventRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.repository = repository;
    }

    public LogEvent ingest(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return repository.save(event);
    }
}
