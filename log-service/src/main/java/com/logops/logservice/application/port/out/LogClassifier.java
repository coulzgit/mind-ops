package com.logops.logservice.application.port.out;

import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

public interface LogClassifier {
    LogAnalysis classify(LogEvent event) throws LogClassificationException;
}
