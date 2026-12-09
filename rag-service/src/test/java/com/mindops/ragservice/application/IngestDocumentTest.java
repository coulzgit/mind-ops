package com.mindops.ragservice.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

class IngestDocumentTest {
    private static final Source SOURCE = new Source("runbook-md-01", "ai/rag/sources/runbook-synthetique.md",
            "1", null, "poc", "rag-service", Set.of("MINDOPS_VIEWER", "MINDOPS_ADMIN"), "0".repeat(64));
    private static final VerifiedIdentity VIEWER =
            new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_VIEWER"));
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void preservesSourceRightsAndUnicodeBoundariesWithoutOverlap() {
        String text = "😀".repeat(1001) + " fin";
        IngestDocument ingestion = ingestion(id -> Optional.of(SOURCE), source -> text);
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
        IngestDocument ingestion = ingestion(id -> Optional.of(SOURCE), source -> "api_key=" + secret);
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

    private static IngestDocument ingestion(SourceCatalog catalog, DocumentReader reader) {
        return new IngestDocument(catalog, reader, new SecretDetector(), new TextChunker(1000), CLOCK);
    }
}
