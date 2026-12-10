package com.mindops.ragservice.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mindops.ragservice.application.exception.IngestionException;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.out.DocumentStorage;
import com.mindops.ragservice.infrastructure.config.IngestionLimits;
import com.mindops.ragservice.infrastructure.config.RagIngestionConfiguration;
import com.mindops.ragservice.infrastructure.ingestion.StoredDocumentReader;
import com.mindops.ragservice.infrastructure.storage.LocalDocumentStorage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class RagIngestionConfigurationTest {
    @TempDir Path temp;
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(RagIngestionConfiguration.class);
    private final byte[] content = "synthetic example".getBytes(StandardCharsets.UTF_8);

    @Test
    void disabledByDefault() {
        context.run(app -> assertThat(app).doesNotHaveBean(IngestDocumentPort.class));
    }

    @Test
    void ingestsFromConfiguredExternalDirectory() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("external"));
        Files.write(directory.resolve("example.md"), content);
        Path catalog = catalog();
        context.withPropertyValues("mindops.rag.ingestion.enabled=true",
                "mindops.rag.ingestion.catalog=" + catalog,
                "mindops.rag.ingestion.source-directory=" + directory)
                .run(app -> {
                    assertThat(app).hasNotFailed().hasSingleBean(IngestDocumentPort.class);
                    var identity = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
                    assertThat(app.getBean(IngestDocumentPort.class).ingest("example", identity))
                            .singleElement().satisfies(fragment -> {
                                assertThat(fragment.text()).isEqualTo("synthetic example");
                                assertThat(fragment.source().uri()).isEqualTo("example.md");
                            });
                });
    }

    @Test
    void acceptsEnvironmentVariableNames() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("external"));
        Path catalog = catalog();
        context.withInitializer(app -> app.getEnvironment().getPropertySources().addFirst(
                new SystemEnvironmentPropertySource("testEnv", Map.of(
                        "MINDOPS_RAG_INGESTION_ENABLED", "true",
                        "MINDOPS_RAG_INGESTION_SOURCE_DIRECTORY", directory.toString(),
                        "MINDOPS_RAG_INGESTION_CATALOG", catalog.toString()))))
                .run(app -> assertThat(app).hasNotFailed().hasSingleBean(IngestDocumentPort.class));
    }

    @Test
    void customStorageUsesSameIntegrityAndExtractionChecks() throws Exception {
        Path catalog = catalog();
        DocumentStorage storage = key -> new ByteArrayInputStream(content);
        context.withBean(DocumentStorage.class, () -> storage)
                .withPropertyValues("mindops.rag.ingestion.enabled=true",
                        "mindops.rag.ingestion.catalog=" + catalog)
                .run(app -> {
                    assertThat(app).hasNotFailed().hasSingleBean(IngestDocumentPort.class);
                    var identity = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
                    assertThat(app.getBean(IngestDocumentPort.class).ingest("example", identity)).hasSize(1);
                });
        Source wrongHash = new Source("example", "example.md", "1", null,
                "poc", "rag-service", Set.of("MINDOPS_ADMIN"), "0".repeat(64));
        assertThatThrownBy(() -> new StoredDocumentReader(storage).read(wrongHash))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: INVALID_DOCUMENT");
    }

    @Test
    void appliesConfiguredLimitsFromProperties() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("external"));
        Files.write(directory.resolve("example.md"), content);
        Path catalog = catalog();
        var identity = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
        context.withPropertyValues("mindops.rag.ingestion.enabled=true",
                "mindops.rag.ingestion.catalog=" + catalog,
                "mindops.rag.ingestion.source-directory=" + directory,
                "mindops.rag.ingestion.limits.chunk-max-length=9")
                .run(app -> assertThat(app.getBean(IngestDocumentPort.class).ingest("example", identity))
                        .extracting(fragment -> fragment.text())
                        .containsExactly("synthetic", " example"));
        context.withPropertyValues("mindops.rag.ingestion.enabled=true",
                "mindops.rag.ingestion.catalog=" + catalog,
                "mindops.rag.ingestion.source-directory=" + directory,
                "mindops.rag.ingestion.limits.max-file-bytes=" + (content.length - 1))
                .run(app -> assertThatThrownBy(() -> app.getBean(IngestDocumentPort.class).ingest("example", identity))
                        .isInstanceOf(IngestionException.class)
                        .hasMessage("Ingestion rejected: LIMIT_EXCEEDED [example]"));
    }

    @Test
    void bindsEveryLimitFromEnvironmentVariablesWithoutUpperBound() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("external"));
        Files.write(directory.resolve("example.md"), content);
        Path catalog = catalog();
        var identity = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
        context.withInitializer(app -> app.getEnvironment().getPropertySources().addFirst(
                new SystemEnvironmentPropertySource("testEnv", Map.ofEntries(
                        Map.entry("MINDOPS_RAG_INGESTION_ENABLED", "true"),
                        Map.entry("MINDOPS_RAG_INGESTION_SOURCE_DIRECTORY", directory.toString()),
                        Map.entry("MINDOPS_RAG_INGESTION_CATALOG", catalog.toString()),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_CHUNK_MAX_LENGTH", "1500"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_FILE_BYTES", "4194304"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_EXTRACTED_CHARS", "9000000"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_EXPANDED_BYTES", "9000001"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_ARCHIVE_ENTRIES", "300"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_PDF_PAGES", "150"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_NESTING_DEPTH", "60"),
                        Map.entry("MINDOPS_RAG_INGESTION_LIMITS_MAX_YAML_CODE_POINTS", "3000000")))))
                .run(app -> {
                    assertThat(app).hasNotFailed();
                    assertThat(app.getBean(IngestionLimits.class)).isEqualTo(
                            new IngestionLimits(1500, 4194304, 9000000, 9000001, 300, 150, 60, 3000000));
                    assertThat(app.getBean(IngestDocumentPort.class).ingest("example", identity)).hasSize(1);
                });
    }

    @Test
    void usesApprovedValuesAsDefaults() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("external"));
        context.withPropertyValues("mindops.rag.ingestion.enabled=true",
                "mindops.rag.ingestion.catalog=" + catalog(),
                "mindops.rag.ingestion.source-directory=" + directory)
                .run(app -> assertThat(app.getBean(IngestionLimits.class))
                        .isEqualTo(IngestionLimits.defaults())
                        .isEqualTo(new IngestionLimits(1000, 2 * 1024 * 1024, 8 * 1024 * 1024,
                                8 * 1024 * 1024, 256, 100, 50, 2 * 1024 * 1024)));
    }

    @Test
    void nonPositiveOrNonNumericLimitsFailStartup() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("external"));
        Path catalog = catalog();
        for (String limit : new String[]{"chunk-max-length=0", "max-file-bytes=0", "max-extracted-chars=-1",
                "max-expanded-bytes=0", "max-archive-entries=0", "max-pdf-pages=0", "max-nesting-depth=0",
                "max-yaml-code-points=0", "chunk-max-length=abc"}) {
            context.withPropertyValues("mindops.rag.ingestion.enabled=true",
                    "mindops.rag.ingestion.catalog=" + catalog,
                    "mindops.rag.ingestion.source-directory=" + directory,
                    "mindops.rag.ingestion.limits." + limit)
                    .run(app -> assertThat(app).as(limit).hasFailed());
        }
    }

    @Test
    void enabledWithoutExistingDirectoryFailsStartup() throws Exception {
        context.withPropertyValues("mindops.rag.ingestion.enabled=true",
                "mindops.rag.ingestion.catalog=" + catalog(),
                "mindops.rag.ingestion.source-directory=" + temp.resolve("missing"))
                .run(app -> assertThat(app).hasFailed());
    }

    @Test
    void rejectsAbsoluteAndTraversingKeys() {
        for (String key : new String[]{"../example.md", "/example.md", "C:\\example.md",
                "folder/example.md", ".", "..", "example.md."}) {
            assertThatThrownBy(() -> new Source("example", key, "1", null,
                    "poc", "rag-service", Set.of("MINDOPS_ADMIN"), "0".repeat(64)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

    }

    @Test
    void storageFailureIsReportedWithoutLeakingProviderDetails() {
        DocumentStorage storage = key -> { throw new IOException("private-provider-details"); };
        Source source = new Source("example", "example.md", "1", null,
                "poc", "rag-service", Set.of("MINDOPS_ADMIN"), "0".repeat(64));
        assertThatThrownBy(() -> new StoredDocumentReader(storage).read(source))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: INVALID_DOCUMENT")
                .hasMessageNotContaining("private-provider-details");
    }

    @Test
    void rejectsDirectTraversalAttemptsOnLocalStorage() throws Exception {
        var storage = new LocalDocumentStorage(temp);
        assertThatThrownBy(() -> storage.open("../example.md")).isInstanceOf(IOException.class);
    }

    private Path catalog() throws Exception {
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        Path catalog = temp.resolve("catalog.tsv");
        Files.writeString(catalog, "example|example.md|1|-|poc|rag-service|MINDOPS_ADMIN|" + hash + "\n");
        return catalog;
    }
}
