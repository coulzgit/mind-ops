package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.LogClassifier;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

public class AnalyzeLogUseCase {
    private final LogClassifier classifier;

    public AnalyzeLogUseCase(LogClassifier classifier) {
        if (classifier == null) {
            throw new IllegalArgumentException("classifier is required");
        }
        this.classifier = classifier;
    }

    public LogAnalysis analyze(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return classifier.classify(event);
    }
}
