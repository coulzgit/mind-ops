package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.LogAnalysisRepository;
import com.logops.logservice.application.port.out.LogClassifier;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

public class AnalyzeLogUseCase {
    private final LogClassifier classifier;
    private final LogAnalysisRepository repository;

    public AnalyzeLogUseCase(
            LogClassifier classifier,
            LogAnalysisRepository repository) {
        if (classifier == null) {
            throw new IllegalArgumentException("classifier is required");
        }
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.classifier = classifier;
        this.repository = repository;
    }

    public LogAnalysis analyze(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return repository.save(classifier.classify(event));
    }
}
