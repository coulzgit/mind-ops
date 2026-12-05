package com.logops.logservice.application.port.out;

import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;

import java.util.Optional;

public interface LogEventRepositoryPort {
    LogEvent save(LogEvent event);

    Optional<LogEvent> findById(LogEventId eventId);
}
