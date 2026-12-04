package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentFamily;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class LogKeywordNormalizer {

    public Map<IncidentFamily, List<String>> normalize(
            Map<IncidentFamily, List<String>> configuredRules) {
        EnumMap<IncidentFamily, List<String>> normalized =
                new EnumMap<>(IncidentFamily.class);
        if (configuredRules == null) {
            return Collections.unmodifiableMap(normalized);
        }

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

    public String normalizeText(String message, java.util.Optional<String> stackTrace) {
        String text = message + " " + stackTrace.orElse("");
        return text.toLowerCase(Locale.ROOT);
    }
}
