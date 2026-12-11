package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.AnswerGenerationException;
import com.mindops.ragservice.application.model.AnswerResult.Status;
import com.mindops.ragservice.application.model.SearchDataClassification;
import com.mindops.ragservice.application.model.SearchResult;
import com.mindops.ragservice.application.model.SourceReference;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import com.mindops.ragservice.application.port.out.TextGenerationPort;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AnswerQuestionUseCaseTest {
    private static final VerifiedIdentity IDENTITY =
            new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_VIEWER"));

    @Test
    void answersFromSearchResultsAndMapsOnlyCitedAuthorizedReferences() {
        SearchFragmentsPort search = mock(SearchFragmentsPort.class);
        TextGenerationPort generation = mock(TextGenerationPort.class);
        when(search.search(eq("question"), eq(SearchDataClassification.SYNTHETIC), eq(IDENTITY), anyInt()))
                .thenReturn(List.of(fragment("allowed-1"), fragment("allowed-2")));
        when(generation.generate(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()))
                .thenReturn("ANSWER\n[[C1]] First fact.\n[[C2]] Second fact.");

        var result = useCase(search, generation).answer("question", IDENTITY);

        assertThat(result.status()).isEqualTo(Status.ANSWERED);
        assertThat(result.citations()).extracting(citation -> citation.source().sourceId())
                .containsExactly("allowed-1", "allowed-2");
        verify(search).search("question", SearchDataClassification.SYNTHETIC, IDENTITY, 5);
    }

    @Test
    void refusesWithoutCallingTheModelWhenAuthorizedContextIsEmpty() {
        SearchFragmentsPort search = mock(SearchFragmentsPort.class);
        TextGenerationPort generation = mock(TextGenerationPort.class);
        when(search.search(eq("question"), eq(SearchDataClassification.SYNTHETIC), eq(IDENTITY), anyInt()))
                .thenReturn(List.of());

        var result = useCase(search, generation).answer("question", IDENTITY);

        assertThat(result.status()).isEqualTo(Status.REFUSED);
        assertThat(result.citations()).isEmpty();
        verifyNoInteractions(generation);
    }

    @Test
    void returnsExplicitRefusalWhenTheModelCannotAnswerFromContext() {
        var search = searchWith(fragment("allowed-1"));
        TextGenerationPort generation = (system, prompt) -> "NO_ANSWER";

        var result = useCase(search, generation).answer("question", IDENTITY);

        assertThat(result.status()).isEqualTo(Status.REFUSED);
        assertThat(result.citations()).isEmpty();
    }

    @Test
    void rejectsInventedCitationsAndOversizedContext() {
        var search = searchWith(fragment("allowed-1"));
        TextGenerationPort generation = (system, prompt) -> "ANSWER\n[[C9]] Fact.";

        assertThatThrownBy(() -> useCase(search, generation).answer("question", IDENTITY))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: INVALID_RESPONSE");

        var oversized = searchWith(new SearchResult("id", "x".repeat(1001),
                fragment("allowed-2").source(), 0.9));
        assertThatThrownBy(() -> useCase(oversized, generation).answer("question", IDENTITY))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: CONTEXT_LIMIT_EXCEEDED");

        TextGenerationPort uncited = (system, prompt) -> "ANSWER\nUnsupported assertion.";
        assertThatThrownBy(() -> useCase(search, uncited).answer("question", IDENTITY))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: INVALID_RESPONSE");

        TextGenerationPort mixedClaims = (system, prompt) ->
                "ANSWER\n[[C1]] Supported fact. Unsupported assertion.";
        assertThatThrownBy(() -> useCase(search, mixedClaims).answer("question", IDENTITY))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: INVALID_RESPONSE");

        TextGenerationPort uncitedLine = (system, prompt) ->
                "ANSWER\n[[C1]] Supported fact.\nUnsupported assertion.";
        assertThatThrownBy(() -> useCase(search, uncitedLine).answer("question", IDENTITY))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: INVALID_RESPONSE");
    }

    @Test
    void rejectsInvalidQuestionBeforeSearching() {
        SearchFragmentsPort search = mock(SearchFragmentsPort.class);

        assertThatThrownBy(() -> useCase(search, (system, prompt) -> "unused")
                .answer("x".repeat(1001), IDENTITY))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: INVALID_REQUEST");
        verifyNoInteractions(search);
    }

    private AnswerQuestionUseCase useCase(SearchFragmentsPort search, TextGenerationPort generation) {
        return new AnswerQuestionUseCase(search, generation, 5, 1000, 5000);
    }

    private SearchFragmentsPort searchWith(SearchResult result) {
        return (question, classification, identity, limit) -> List.of(result);
    }

    private SearchResult fragment(String sourceId) {
        var reference = new SourceReference(sourceId, "synthetic://" + sourceId, "v1", null,
                "0".repeat(64), 0, 10, Instant.parse("2026-01-01T00:00:00Z"));
        return new SearchResult(sourceId + ":v1:0", "synthetic fragment", reference, 0.9);
    }
}
