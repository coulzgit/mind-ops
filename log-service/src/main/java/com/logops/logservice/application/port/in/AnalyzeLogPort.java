package com.logops.logservice.application.port.in;

import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

public interface AnalyzeLogPort {
    LogAnalysis analyze(LogEvent event);
}
