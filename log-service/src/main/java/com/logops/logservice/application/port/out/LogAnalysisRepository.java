package com.logops.logservice.application.port.out;

import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEventId;

import java.util.Optional;

public interface LogAnalysisRepository {
    LogAnalysis save(LogAnalysis analysis);

    Optional<LogAnalysis> findByEventId(LogEventId eventId);
}
