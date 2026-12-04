package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.application.port.out.LogClassifier;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEvent;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class DeterministicLogClassifier implements LogClassifier {
    private final Map<IncidentFamily, List<String>> rules;

    public DeterministicLogClassifier(LogClassificationProperties properties) {
        if (properties == null || properties.getRules() == null) {
            throw new IllegalArgumentException("classification properties are required");
        }
        this.rules = normalizedRules(properties.getRules());
    }

    private Map<IncidentFamily, List<String>> normalizedRules(
            Map<IncidentFamily, List<String>> configuredRules) {
        EnumMap<IncidentFamily, List<String>> normalized =
                new EnumMap<>(IncidentFamily.class);
        for (Map.Entry<IncidentFamily, List<String>> entry : configuredRules.entrySet()) {
            if (entry.getKey() == null || entry.getKey() == IncidentFamily.UNKNOWN) {
                continue;
            }
            if (entry.getValue() == null) {
                continue;
            }
            List<String> terms = entry.getValue().stream()
                    .filter(Objects::nonNull)
                    .map(term -> term.trim().toLowerCase(Locale.ROOT))
                    .filter(term -> !term.isBlank())
                    .distinct()
                    .toList();
            normalized.put(entry.getKey(), terms);
        }
        return Collections.unmodifiableMap(normalized);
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
                classifySeverity(event.level()));
    }

    private IncidentFamily classifyFamily(LogEvent event) {
        String text = (event.message() + " " + event.stackTrace().orElse(""))
                .toLowerCase(Locale.ROOT);

        for (IncidentFamily family : List.of(
                IncidentFamily.SECURITY,
                IncidentFamily.TIMEOUT,
                IncidentFamily.CONNECTION,
                IncidentFamily.RESOURCE,
                IncidentFamily.DATABASE,
                IncidentFamily.APPLICATION)) {
            if (contains(text, rules.getOrDefault(family, List.of()))) {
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

    private IncidentSeverity classifySeverity(LogLevel level) {
        return switch (level) {
            case FATAL -> IncidentSeverity.CRITICAL;
            case ERROR -> IncidentSeverity.HIGH;
            case WARN -> IncidentSeverity.MEDIUM;
            case INFO, DEBUG, TRACE -> IncidentSeverity.LOW;
        };
    }
}
