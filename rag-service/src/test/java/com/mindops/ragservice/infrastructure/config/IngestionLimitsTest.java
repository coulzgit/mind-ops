package com.mindops.ragservice.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class IngestionLimitsTest {
    @Test
    void defaultsAreTheApprovedAdrValues() {
        assertThat(IngestionLimits.defaults()).isEqualTo(new IngestionLimits(
                1000, 2 * 1024 * 1024, 8 * 1024 * 1024, 8 * 1024 * 1024, 256, 100, 50, 2 * 1024 * 1024));
    }

    @Test
    void acceptsValuesAboveDefaultsWithoutUpperBound() {
        var limits = new IngestionLimits(Integer.MAX_VALUE, Integer.MAX_VALUE - 1, Integer.MAX_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertThat(limits.chunkMaxLength()).isEqualTo(Integer.MAX_VALUE);
        assertThat(limits.maxFileBytes()).isEqualTo(Integer.MAX_VALUE - 1);
    }

    @Test
    void acceptsMinimumValueOfOne() {
        assertThat(new IngestionLimits(1, 1, 1, 1, 1, 1, 1, 1).maxPdfPages()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    void rejectsNonPositiveValueNamingTheProperty(int index) {
        int[] values = {1000, 1, 1, 1, 1, 1, 1, 1};
        String[] names = {"chunk-max-length", "max-file-bytes", "max-extracted-chars", "max-expanded-bytes",
                "max-archive-entries", "max-pdf-pages", "max-nesting-depth", "max-yaml-code-points"};
        for (int invalid : new int[]{0, -1, Integer.MIN_VALUE}) {
            values[index] = invalid;
            int[] v = values.clone();
            assertThatThrownBy(() -> new IngestionLimits(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7]))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("mindops.rag.ingestion.limits." + names[index] + " must be positive");
        }
    }
}
