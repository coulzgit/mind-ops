package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.application.port.out.LogClassifierPort;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DeterministicLogClassifier implements LogClassifierPort {
    private final Map<IncidentFamily, List<String>> rules;
    private final List<IncidentFamily> priority;
    private final LogKeywordNormalizer normalizer;
    private final LogSeverityMapper severityMapper;

    public DeterministicLogClassifier(
            LogClassificationProperties properties,
            LogKeywordNormalizer normalizer,
            LogSeverityMapper severityMapper) {
        if (properties == null || properties.getRules() == null) {
            throw new IllegalArgumentException("classification properties are required");
        }
        if (normalizer == null) {
            throw new IllegalArgumentException("normalizer is required");
        }
        if (severityMapper == null) {
            throw new IllegalArgumentException("severityMapper is required");
        }
        this.normalizer = normalizer;
        this.severityMapper = severityMapper;
        this.rules = normalizer.normalize(properties.getRules());
        this.priority = properties.getPriority().stream()
                .filter(Objects::nonNull)
                .filter(family -> family != IncidentFamily.UNKNOWN)
                .distinct()
                .toList();
    }

    public DeterministicLogClassifier(LogClassificationProperties properties) {
        this(
                properties,
                new LogKeywordNormalizer(),
                new LogSeverityMapper(properties == null ? null : properties.getSeverities()));
    }

    @Override
    public LogAnalysis classify(LogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("event is required");
        }
        return new LogAnalysis(
                event.id(),
                event.level(),
                classifyFamily(event),
                severityMapper.severityFor(event.level()));
    }

    private IncidentFamily classifyFamily(LogEvent event) {
        String text = normalizer.normalizeText(event.message(), event.stackTrace());

        for (IncidentFamily family : priority) {
            if (contains(text, rules.getOrDefault(family, List.of()))) {
                return family;
            }
        }
        for (IncidentFamily family : rules.keySet()) {
            if (!priority.contains(family)
                    && contains(text, rules.getOrDefault(family, List.of()))) {
                return family;
            }
        }
        return IncidentFamily.UNKNOWN;
    }

    private boolean contains(String text, List<String> terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }
}
