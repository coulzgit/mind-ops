package com.logops.logservice.application.port.in;

import com.logops.logservice.domain.model.LogEvent;

public interface IngestLogEventPort {
    LogEvent ingest(LogEvent event);
}
