package com.mindops.ragservice.presentation;

import com.mindops.ragservice.application.model.AnswerCitation;
import com.mindops.ragservice.application.model.AnswerResult;
import com.mindops.ragservice.application.model.AnswerResult.Status;
import com.mindops.ragservice.application.exception.AnswerGenerationException;
import com.mindops.ragservice.application.exception.AnswerGenerationException.Reason;
import com.mindops.ragservice.application.model.SourceReference;
import com.mindops.ragservice.application.port.in.AnswerQuestionPort;
import com.mindops.ragservice.infrastructure.web.RagAccessPrincipal;
import com.mindops.ragservice.presentation.dto.AnswerQuestionRequest;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnswerQuestionControllerTest {
    private static final AnswerQuestionRequest REQUEST =
            new AnswerQuestionRequest("synthetic question", "poc", "rag-service");

    @Test
    void requiresSyntheticRoleAndARequestedScopeInsideTheAuthenticatedScope() {
        AnswerQuestionPort port = mock(AnswerQuestionPort.class);
        var controller = new AnswerQuestionController(port);
        var noSyntheticRole = authentication(Set.of("MINDOPS_VIEWER"), Set.of("poc"), Set.of("rag-service"));
        var noSourceRole = authentication(Set.of("MINDOPS_RAG_SYNTHETIC"), Set.of("poc"), Set.of("rag-service"));
        var wrongScope = authentication(Set.of("MINDOPS_VIEWER", "MINDOPS_RAG_SYNTHETIC"),
                Set.of("prod"), Set.of("rag-service"));

        assertThatThrownBy(() -> controller.answer(noSyntheticRole, REQUEST))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> controller.answer(noSourceRole, REQUEST))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> controller.answer(wrongScope, REQUEST))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void mapsAuthorizedAnswerToTheApiContract() {
        AnswerQuestionPort port = mock(AnswerQuestionPort.class);
        var source = new SourceReference("synthetic-doc", "synthetic://doc", "v1", null, "0".repeat(64),
                0, 8, Instant.parse("2026-01-01T00:00:00Z"));
        when(port.answer(any(), any())).thenReturn(new AnswerResult(Status.ANSWERED, "Grounded [[C1]].",
                List.of(new AnswerCitation("C1", source))));
        var identity = authentication(Set.of("MINDOPS_VIEWER", "MINDOPS_RAG_SYNTHETIC"),
                Set.of("poc"), Set.of("rag-service"));

        var response = new AnswerQuestionController(port).answer(identity, REQUEST);

        assertThat(response.status()).isEqualTo("ANSWERED");
        assertThat(response.citations()).singleElement()
                .satisfies(citation -> {
                    assertThat(citation.source().sourceId()).isEqualTo(source.sourceId());
                    assertThat(citation.source().sourceUri()).isEqualTo(source.sourceUri());
                    assertThat(citation.source().sha256()).isEqualTo(source.sha256());
                });
        verify(port).answer("synthetic question",
                new com.mindops.ragservice.application.model.VerifiedIdentity(
                        "poc", "rag-service", Set.of("MINDOPS_VIEWER")));
    }

    @Test
    void mapsProviderFailureToASecretFreeUnavailableResponse() {
        var response = new AnswerQuestionController(mock(AnswerQuestionPort.class))
                .handleGenerationFailure(new AnswerGenerationException(Reason.PROVIDER_FAILURE));

        assertThat(response.getStatusCode().value()).isEqualTo(503);
        assertThat(response.getBody().getDetail()).isEqualTo("RAG answer generation failed");
    }

    private UsernamePasswordAuthenticationToken authentication(Set<String> roles,
                                                                 Set<String> environments,
                                                                 Set<String> services) {
        RagAccessPrincipal principal = new RagAccessPrincipal() {
            public Set<String> environments() { return environments; }
            public Set<String> services() { return services; }
        };
        var authorities = roles.stream().map(SimpleGrantedAuthority::new).toList();
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, authorities);
    }
}
