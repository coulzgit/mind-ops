package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.IngestionException;
import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.out.DocumentReader;
import com.mindops.ragservice.application.port.out.SourceCatalog;
import com.mindops.ragservice.application.service.SecretDetector;
import com.mindops.ragservice.application.service.TextChunker;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class IngestDocumentUseCaseTest {
    private static final Source SOURCE = new Source("runbook-md-01", "runbook-synthetique.md",
            "1", null, "poc", "rag-service", Set.of("MINDOPS_VIEWER", "MINDOPS_ADMIN"), "0".repeat(64));
    private static final VerifiedIdentity VIEWER =
            new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_VIEWER"));
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void preservesSourceRightsAndUnicodeBoundariesWithoutOverlap() {
        String text = "😀".repeat(1001) + " fin";
        IngestDocumentUseCase ingestion = ingestion(id -> Optional.of(SOURCE), source -> text);
        List<Fragment> fragments = ingestion.ingest(SOURCE.id(), VIEWER);

        assertThat(fragments).hasSize(2);
        assertThat(fragments).allSatisfy(fragment -> {
            assertThat(fragment.source()).isEqualTo(SOURCE);
            assertThat(fragment.text().codePointCount(0, fragment.text().length())).isLessThanOrEqualTo(1000);
            assertThat(fragment.ingestedAt()).isEqualTo(CLOCK.instant());
        });
        assertThat(fragments.get(0).endCodePoint()).isEqualTo(fragments.get(1).startCodePoint());
        assertThat(fragments.stream().map(Fragment::text).reduce("", String::concat)).isEqualTo(text);
    }

    @Test
    void deniesUnknownAndUnauthorizedSourcesBeforeReading() {
        DocumentReader reader = mock(DocumentReader.class);
        assertThatThrownBy(() -> ingestion(id -> Optional.empty(), reader).ingest("unknown", VIEWER))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: UNKNOWN_SOURCE");
        var unauthorized = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_OPERATOR"));
        assertThatThrownBy(() -> ingestion(id -> Optional.of(SOURCE), reader).ingest(SOURCE.id(), unauthorized))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: ACCESS_DENIED [runbook-md-01]");
        var wrongEnvironment = new VerifiedIdentity("other", "rag-service", Set.of("MINDOPS_VIEWER"));
        assertThatThrownBy(() -> ingestion(id -> Optional.of(SOURCE), reader).ingest(SOURCE.id(), wrongEnvironment))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: ACCESS_DENIED [runbook-md-01]");
        verifyNoInteractions(reader);
    }

    @Test
    void rejectsSecretsWithoutLeakingTheirValues() {
        String secret = "fictional-value";
        IngestDocumentUseCase ingestion = ingestion(id -> Optional.of(SOURCE), source -> "api_key=" + secret);
        assertThatThrownBy(() -> ingestion.ingest(SOURCE.id(), VIEWER))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: SECRET_DETECTED [runbook-md-01]")
                .hasMessageNotContaining(secret);
    }

    @Test
    void prefersNewlineThenWordBoundaries() {
        assertThat(new TextChunker(8).split("titre\nmots suivants"))
                .extracting(TextChunker.Chunk::text)
                .containsExactly("titre\n", "mots ", "suivants");
    }

    @Test
    void deniesNullIdentityAndWrongServiceBeforeReading() {
        DocumentReader reader = mock(DocumentReader.class);
        IngestDocumentUseCase ingestion = ingestion(id -> Optional.of(SOURCE), reader);
        var wrongService = new VerifiedIdentity("poc", "other-service", Set.of("MINDOPS_VIEWER"));

        assertThatThrownBy(() -> ingestion.ingest(SOURCE.id(), null))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: ACCESS_DENIED [runbook-md-01]");
        assertThatThrownBy(() -> ingestion.ingest(SOURCE.id(), wrongService))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: ACCESS_DENIED [runbook-md-01]");
        verifyNoInteractions(reader);
    }

    @Test
    void preservesDistinctSourceAndIngestionDatesAndFragmentPositions() {
        Source dated = new Source("dated", "dated.md", "v2", LocalDate.of(2025, 6, 12),
                "poc", "rag-service", Set.of("MINDOPS_VIEWER"), "0".repeat(64));
        IngestDocumentUseCase ingestion = new IngestDocumentUseCase(id -> Optional.of(dated), source -> "abcdef",
                new SecretDetector(), new TextChunker(4), CLOCK);
        List<Fragment> fragments = ingestion.ingest("dated", VIEWER);

        assertThat(fragments).hasSize(2);
        assertThat(fragments.get(0).id()).isEqualTo("dated:v2:0");
        assertThat(fragments.get(0).startCodePoint()).isZero();
        assertThat(fragments.get(0).endCodePoint()).isEqualTo(4);
        assertThat(fragments.get(1).id()).isEqualTo("dated:v2:4");
        assertThat(fragments.get(1).startCodePoint()).isEqualTo(4);
        assertThat(fragments.get(1).endCodePoint()).isEqualTo(6);
        assertThat(fragments.get(1).source().sourceDate()).isEqualTo(LocalDate.of(2025, 6, 12));
        assertThat(fragments.get(1).ingestedAt()).isEqualTo(CLOCK.instant());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "-----BEGIN PRIVATE KEY----- fictional",
            "-----BEGIN RSA PRIVATE KEY----- fictional",
            "Bearer fictional-value",
            "password=fictional-value",
            "\"api-key\": \"fictional-value\"",
            "secret: fictional-value",
            "token=fictional-value"
    })
    void rejectsApprovedSecretMarkersBeforeSplitting(String marker) {
        String text = "a".repeat(998) + " " + marker;
        IngestDocumentUseCase ingestion = ingestion(id -> Optional.of(SOURCE), source -> text);
        assertThatThrownBy(() -> ingestion.ingest(SOURCE.id(), VIEWER))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: SECRET_DETECTED [runbook-md-01]")
                .hasMessageNotContaining("fictional");
    }

    @Test
    void rejectsEmptyDocumentsAndPreservesSafeReaderFailure() {
        for (String text : List.of("", " \n\t")) {
            assertThatThrownBy(() -> ingestion(id -> Optional.of(SOURCE), source -> text)
                    .ingest(SOURCE.id(), VIEWER))
                    .isInstanceOf(IngestionException.class)
                    .hasMessage("Ingestion rejected: INVALID_DOCUMENT [runbook-md-01]");
        }
        IngestDocumentUseCase ingestion = ingestion(id -> Optional.of(SOURCE), source -> {
            throw new IngestionException(IngestionException.Reason.LIMIT_EXCEEDED);
        });
        assertThatThrownBy(() -> ingestion.ingest(SOURCE.id(), VIEWER))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: LIMIT_EXCEEDED [runbook-md-01]");
    }

    @Test
    void enforcesConfiguredChunkLimitsForUnbrokenUnicodeText() {
        assertThatThrownBy(() -> new TextChunker(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new TextChunker(1500).split("a".repeat(1500))).hasSize(1);
        String text = "😀".repeat(2001);
        var chunks = new TextChunker(1000).split(text);
        assertThat(chunks).hasSize(3);
        assertThat(chunks).extracting(TextChunker.Chunk::start).containsExactly(0, 1000, 2000);
        assertThat(chunks).extracting(TextChunker.Chunk::end).containsExactly(1000, 2000, 2001);
        assertThat(chunks.stream().map(TextChunker.Chunk::text).reduce("", String::concat)).isEqualTo(text);
    }

    private static IngestDocumentUseCase ingestion(SourceCatalog catalog, DocumentReader reader) {
        return new IngestDocumentUseCase(catalog, reader, new SecretDetector(), new TextChunker(1000), CLOCK);
    }
}
