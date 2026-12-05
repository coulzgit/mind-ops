package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.in.AnalyzeLogPort;
import com.logops.logservice.application.port.out.LogAnalysisRepositoryPort;
import com.logops.logservice.application.port.out.LogClassifierPort;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

public class AnalyzeLogUseCase implements AnalyzeLogPort {
    private final LogClassifierPort classifier;
    private final LogAnalysisRepositoryPort repository;

    public AnalyzeLogUseCase(
            LogClassifierPort classifier,
            LogAnalysisRepositoryPort repository) {
        if (classifier == null) {
            throw new IllegalArgumentException("classifier is required");
        }
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.classifier = classifier;
        this.repository = repository;
    }

    @Override
    public LogAnalysis analyze(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return repository.save(classifier.classify(event));
    }
}
