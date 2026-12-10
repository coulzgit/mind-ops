package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.in.IndexFragmentsPort;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IngestAndIndexDocumentUseCaseTest {
    private final IngestDocumentPort ingestion = mock(IngestDocumentPort.class);
    private final IndexFragmentsPort indexing = mock(IndexFragmentsPort.class);
    private final IngestAndIndexDocumentUseCase useCase =
            new IngestAndIndexDocumentUseCase(ingestion, indexing);
    private final VerifiedIdentity identity = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
    private final Source source = new Source("runbook-md-01", "runbook-synthetique.md", "v1",
            LocalDate.of(2026, 1, 1), "poc", "rag-service", Set.of("MINDOPS_ADMIN"), "0".repeat(64));
    private final List<Fragment> fragments = List.of(new Fragment("runbook-md-01:v1:0",
            "synthetic text", source, 0, 14, Instant.parse("2026-01-01T00:00:00Z")));

    @Test
    void indexesOnlyFragmentsReturnedByTheAuthorizedIngestionPort() {
        when(ingestion.ingest("runbook-md-01", identity)).thenReturn(fragments);

        assertThat(useCase.ingestAndIndex("runbook-md-01", identity)).isSameAs(fragments);

        verify(indexing).index(fragments);
    }

    @Test
    void doesNotIndexWhenIngestionRejectsTheRequest() {
        when(ingestion.ingest("runbook-md-01", identity))
                .thenThrow(new IllegalStateException("ingestion rejected"));

        assertThatThrownBy(() -> useCase.ingestAndIndex("runbook-md-01", identity))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("ingestion rejected");

        verify(indexing, never()).index(org.mockito.ArgumentMatchers.anyList());
    }
}
