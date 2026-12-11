package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.SearchException;
import com.mindops.ragservice.application.model.FragmentSearchMatch;
import com.mindops.ragservice.application.model.SearchDataClassification;
import com.mindops.ragservice.application.model.SearchPolicy;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentSearchPort;
import com.mindops.ragservice.application.port.out.SourceDirectory;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchFragmentsUseCaseTest {
    private static final VerifiedIdentity VIEWER =
            new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_VIEWER"));
    private static final Source SOURCE = new Source("runbook-md-01", "runbook-synthetique.md", "v1",
            LocalDate.of(2026, 1, 1), "poc", "rag-service", Set.of("MINDOPS_VIEWER"), "0".repeat(64));

    @Test
    void returnsRelevantAuthorizedFragmentsWithUsableProvenance() {
        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        FragmentSearchPort index = mock(FragmentSearchPort.class);
        when(embeddings.embedQuery("synthetic question")).thenReturn(vector());
        when(index.search(any(), any(), anyList(), anyInt())).thenReturn(List.of(match("runbook-md-01", "v1")));

        var results = useCase(embeddings, index, List.of(SOURCE), 5)
                .search("synthetic question", SearchDataClassification.SYNTHETIC, VIEWER, 3);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().source())
                .satisfies(reference -> {
                    assertThat(reference.sourceId()).isEqualTo(SOURCE.id());
                    assertThat(reference.sourceUri()).isEqualTo(SOURCE.uri());
                    assertThat(reference.version()).isEqualTo("v1");
                    assertThat(reference.sha256()).isEqualTo("0".repeat(64));
                    assertThat(reference.startCodePoint()).isZero();
                    assertThat(reference.endCodePoint()).isEqualTo(15);
                });
        verify(index).search(any(), org.mockito.ArgumentMatchers.eq(VIEWER),
                org.mockito.ArgumentMatchers.eq(List.of(SOURCE)), org.mockito.ArgumentMatchers.eq(3));
    }

    @Test
    void skipsEmbeddingAndIndexForUnauthorizedSources() {
        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        FragmentSearchPort index = mock(FragmentSearchPort.class);
        Source restricted = new Source("private-doc", "private.md", "v1", null, "poc", "rag-service",
                Set.of("MINDOPS_ADMIN"), "1".repeat(64));

        assertThat(useCase(embeddings, index, List.of(restricted), 5)
                .search("synthetic question", SearchDataClassification.SYNTHETIC, VIEWER, 2)).isEmpty();

        verifyNoInteractions(embeddings, index);
    }

    @Test
    void returnsEmptyWhenTheAuthorizedSearchHasNoMatches() {
        EmbeddingPort embeddings = text -> vector();
        FragmentSearchPort index = (embedding, identity, ids, limit) -> List.of();

        assertThat(useCase(embeddings, index, List.of(SOURCE), 5)
                .search("synthetic question", SearchDataClassification.SYNTHETIC, VIEWER, 5)).isEmpty();
    }

    @Test
    void rejectsInvalidLimitsQueriesAndStaleIndexedVersions() {
        EmbeddingPort embeddings = text -> vector();
        FragmentSearchPort index = (embedding, identity, ids, limit) -> List.of(match("runbook-md-01", "old"));
        var useCase = useCase(embeddings, index, List.of(SOURCE), 5);

        assertThatThrownBy(() -> useCase.search("question", SearchDataClassification.SYNTHETIC, VIEWER, 6))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: INVALID_LIMIT");
        assertThatThrownBy(() -> useCase.search(" ", SearchDataClassification.SYNTHETIC, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: INVALID_QUERY");
        assertThatThrownBy(() -> useCase.search("question", SearchDataClassification.SYNTHETIC, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: INDEX_INCONSISTENT");
    }

    @Test
    void rejectsMissingIdentityAndInvalidEmbeddingWithoutSearching() {
        EmbeddingPort embeddings = text -> new float[768];
        FragmentSearchPort index = mock(FragmentSearchPort.class);
        var useCase = useCase(embeddings, index, List.of(SOURCE), 5);

        assertThatThrownBy(() -> useCase.search("question", SearchDataClassification.SYNTHETIC, null, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: ACCESS_DENIED");
        assertThatThrownBy(() -> useCase.search("question", SearchDataClassification.SYNTHETIC, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: EMBEDDING_FAILED");
        verifyNoInteractions(index);
    }

    @Test
    void rejectsUnclassifiedOrNonSyntheticQueriesBeforeEmbedding() {
        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        FragmentSearchPort index = mock(FragmentSearchPort.class);
        var useCase = useCase(embeddings, index, List.of(SOURCE), 5);

        assertThatThrownBy(() -> useCase.search("possibly sensitive", null, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: DATA_NOT_APPROVED");
        assertThatThrownBy(() -> useCase.search("possibly sensitive",
                SearchDataClassification.CONFIDENTIAL, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: DATA_NOT_APPROVED");
        verifyNoInteractions(embeddings, index);
    }

    @Test
    void rejectsCloudSearchUnlessExplicitlyEnabled() {
        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        FragmentSearchPort index = mock(FragmentSearchPort.class);
        var useCase = new SearchFragmentsUseCase(embeddings, index, () -> List.of(SOURCE),
                new SearchPolicy(5, 1000, false));

        assertThatThrownBy(() -> useCase.search("synthetic question",
                SearchDataClassification.SYNTHETIC, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: CLOUD_SEARCH_DISABLED");
        verifyNoInteractions(embeddings, index);
    }

    @Test
    void rejectsQueriesAboveTheConfiguredCodePointLimitBeforeEmbedding() {
        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        FragmentSearchPort index = mock(FragmentSearchPort.class);
        var useCase = new SearchFragmentsUseCase(embeddings, index, () -> List.of(SOURCE),
                new SearchPolicy(5, 2, true));

        assertThatThrownBy(() -> useCase.search("abc", SearchDataClassification.SYNTHETIC, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: QUERY_TOO_LONG");
        verifyNoInteractions(embeddings, index);
    }

    @Test
    void rejectsDateProvenanceThatDiffersFromTheTrustedCatalog() {
        EmbeddingPort embeddings = text -> vector();
        FragmentSearchPort index = (embedding, identity, ids, limit) -> List.of(
                new FragmentSearchMatch("runbook-md-01:v1:0", "synthetic fragment", SOURCE.id(), "v1",
                        LocalDate.of(2026, 1, 2), SOURCE.sha256(), 0, 15,
                        Instant.parse("2026-01-01T00:00:00Z"), 0.9));

        assertThatThrownBy(() -> useCase(embeddings, index, List.of(SOURCE), 5)
                .search("synthetic question", SearchDataClassification.SYNTHETIC, VIEWER, 1))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: INDEX_INCONSISTENT");
    }

    private static SearchFragmentsUseCase useCase(EmbeddingPort embeddings, FragmentSearchPort index,
                                                  List<Source> sources, int maxResults) {
        SourceDirectory directory = () -> sources;
        return new SearchFragmentsUseCase(embeddings, index, directory, new SearchPolicy(maxResults, 1000, true));
    }

    private static FragmentSearchMatch match(String sourceId, String version) {
        return new FragmentSearchMatch(sourceId + ":" + version + ":0", "synthetic fragment", sourceId,
                version, LocalDate.of(2026, 1, 1), "0".repeat(64), 0, 15,
                Instant.parse("2026-01-01T00:00:00Z"), 0.9);
    }

    private static float[] vector() {
        float[] vector = new float[768];
        vector[0] = 1;
        return vector;
    }
}
