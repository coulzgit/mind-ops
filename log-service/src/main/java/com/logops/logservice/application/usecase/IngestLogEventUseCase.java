package com.logops.logservice.application.usecase;

import com.logops.logservice.domain.model.LogEvent;

public class IngestLogEventUseCase {

    public LogEvent ingest(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return event;
    }
}
