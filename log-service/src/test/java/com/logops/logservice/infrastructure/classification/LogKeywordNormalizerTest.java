package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentFamily;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogKeywordNormalizerTest {

    private final LogKeywordNormalizer normalizer = new LogKeywordNormalizer();

    @Test
    void normalizesRulesAndText() {
        Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);
        rules.put(IncidentFamily.APPLICATION,
                Arrays.asList("  Failed  ", null, "FAILED", " "));

        Map<IncidentFamily, List<String>> normalized = normalizer.normalize(rules);

        assertEquals(List.of("failed"), normalized.get(IncidentFamily.APPLICATION));
        assertEquals("payment failed java.lang.illegalstateexception",
                normalizer.normalizeText(
                        "Payment Failed",
                        Optional.of("java.lang.IllegalStateException")));
    }

    @Test
    void ignoresUnknownFamilyAndNullRules() {
        Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);
        rules.put(IncidentFamily.UNKNOWN, List.of("unknown"));
        rules.put(IncidentFamily.DATABASE, null);

        Map<IncidentFamily, List<String>> normalized = normalizer.normalize(rules);

        assertTrue(normalized.isEmpty());
    }
}
