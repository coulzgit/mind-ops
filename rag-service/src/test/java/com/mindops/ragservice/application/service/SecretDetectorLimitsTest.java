package com.mindops.ragservice.application.service;

import com.mindops.ragservice.application.exception.IngestionException;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class SecretDetectorLimitsTest {
    @Test
    void handlesMaximumFileSizeWithoutQuadraticBacktracking() {
        String text = "password" + " ".repeat(2 * 1024 * 1024 - 9) + ".";
        String keys = "password ".repeat(200_000);
        String privateKeyPrefix = "-----BEGIN " + "A".repeat(2 * 1024 * 1024 - 11);
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            new SecretDetector().verify(text);
            new SecretDetector().verify(keys);
            new SecretDetector().verify(privateKeyPrefix);
        });
    }

    @Test
    void stillRejectsAnAssignmentAfterLongWhitespaceWithoutExposingValue() {
        String text = "password" + " ".repeat(100_000) + "=fictional-value";
        assertTimeoutPreemptively(Duration.ofSeconds(5), () ->
                assertThatThrownBy(() -> new SecretDetector().verify(text))
                        .isInstanceOf(IngestionException.class)
                        .hasMessage("Ingestion rejected: SECRET_DETECTED")
                        .hasMessageNotContaining("fictional-value"));
    }

    @Test
    void rejectsPrivateKeyMarkersWithArbitraryAlphabeticPrefixes() {
        for (String marker : new String[]{"-----BEGIN PRIVATE KEY-----",
                "-----BEGIN RSA PRIVATE KEY-----", "-----BEGIN CUSTOM PRIVATE KEY-----"}) {
            assertThatThrownBy(() -> new SecretDetector().verify(marker))
                    .isInstanceOf(IngestionException.class)
                    .hasMessage("Ingestion rejected: SECRET_DETECTED");
        }
    }
}
