package com.mindops.ragservice.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configurable ingestion limits. Defaults are the values approved in the T12/T13 ADR;
 * they can be changed through {@code mindops.rag.ingestion.limits.*} or the matching
 * {@code MINDOPS_RAG_INGESTION_LIMITS_*} environment variables.
 */
@ConfigurationProperties("mindops.rag.ingestion.limits")
public record IngestionLimits(
        @DefaultValue(CHUNK_MAX_LENGTH) int chunkMaxLength,
        @DefaultValue(MAX_FILE_BYTES) int maxFileBytes,
        @DefaultValue(MAX_EXTRACTED_CHARS) int maxExtractedChars,
        @DefaultValue(MAX_EXPANDED_BYTES) int maxExpandedBytes,
        @DefaultValue(MAX_ARCHIVE_ENTRIES) int maxArchiveEntries,
        @DefaultValue(MAX_PDF_PAGES) int maxPdfPages,
        @DefaultValue(MAX_NESTING_DEPTH) int maxNestingDepth,
        @DefaultValue(MAX_YAML_CODE_POINTS) int maxYamlCodePoints) {

    static final String CHUNK_MAX_LENGTH = "1000";
    static final String MAX_FILE_BYTES = "2097152";
    static final String MAX_EXTRACTED_CHARS = "8388608";
    static final String MAX_EXPANDED_BYTES = "8388608";
    static final String MAX_ARCHIVE_ENTRIES = "256";
    static final String MAX_PDF_PAGES = "100";
    static final String MAX_NESTING_DEPTH = "50";
    static final String MAX_YAML_CODE_POINTS = "2097152";

    public IngestionLimits {
        requirePositive("chunk-max-length", chunkMaxLength);
        requirePositive("max-file-bytes", maxFileBytes);
        requirePositive("max-extracted-chars", maxExtractedChars);
        requirePositive("max-expanded-bytes", maxExpandedBytes);
        requirePositive("max-archive-entries", maxArchiveEntries);
        requirePositive("max-pdf-pages", maxPdfPages);
        requirePositive("max-nesting-depth", maxNestingDepth);
        requirePositive("max-yaml-code-points", maxYamlCodePoints);
    }

    public static IngestionLimits defaults() {
        return new IngestionLimits(parse(CHUNK_MAX_LENGTH), parse(MAX_FILE_BYTES),
                parse(MAX_EXTRACTED_CHARS), parse(MAX_EXPANDED_BYTES), parse(MAX_ARCHIVE_ENTRIES),
                parse(MAX_PDF_PAGES), parse(MAX_NESTING_DEPTH), parse(MAX_YAML_CODE_POINTS));
    }

    private static int parse(String value) {
        return Integer.parseInt(value);
    }

    private static void requirePositive(String name, int value) {
        if (value < 1) {
            throw new IllegalArgumentException("mindops.rag.ingestion.limits." + name + " must be positive");
        }
    }
}
