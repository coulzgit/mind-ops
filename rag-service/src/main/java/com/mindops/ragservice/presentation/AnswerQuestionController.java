package com.mindops.ragservice.presentation;

import com.mindops.ragservice.application.exception.AnswerGenerationException;
import com.mindops.ragservice.application.exception.SearchException;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.AnswerQuestionPort;
import com.mindops.ragservice.infrastructure.web.RagAccessPrincipal;
import com.mindops.ragservice.presentation.dto.AnswerQuestionRequest;
import com.mindops.ragservice.presentation.dto.AnswerQuestionResponse;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/rag")
public class AnswerQuestionController {
    private static final String SYNTHETIC_ROLE = "MINDOPS_RAG_SYNTHETIC";
    private static final Set<String> SOURCE_ROLES =
            Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN");
    private final AnswerQuestionPort answerQuestion;

    public AnswerQuestionController(AnswerQuestionPort answerQuestion) {
        this.answerQuestion = answerQuestion;
    }

    @PostMapping("/answers")
    public AnswerQuestionResponse answer(Authentication authentication,
                                         @RequestBody AnswerQuestionRequest request) {
        if (request == null || request.question() == null || request.question().isBlank()
                || request.environment() == null || request.service() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid RAG question");
        }
        return AnswerQuestionResponse.from(answerQuestion.answer(request.question(),
                identity(authentication, request.environment(), request.service())));
    }

    @ExceptionHandler(AnswerGenerationException.class)
    public ResponseEntity<ProblemDetail> handleGenerationFailure(AnswerGenerationException exception) {
        HttpStatus status = switch (exception.reason()) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case CONTEXT_LIMIT_EXCEEDED -> HttpStatus.UNPROCESSABLE_ENTITY;
            case INVALID_RESPONSE -> HttpStatus.BAD_GATEWAY;
            case PROVIDER_FAILURE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ResponseEntity.status(status)
                .body(ProblemDetail.forStatusAndDetail(status, "RAG answer generation failed"));
    }

    @ExceptionHandler(SearchException.class)
    public ResponseEntity<ProblemDetail> handleSearchFailure(SearchException exception) {
        HttpStatus status = switch (exception.reason()) {
            case ACCESS_DENIED, DATA_NOT_APPROVED -> HttpStatus.FORBIDDEN;
            case INVALID_QUERY, QUERY_TOO_LONG, INVALID_LIMIT -> HttpStatus.BAD_REQUEST;
            case CLOUD_SEARCH_DISABLED -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_GATEWAY;
        };
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, "RAG search failed"));
    }

    private VerifiedIdentity identity(Authentication authentication, String environment, String service) {
        if (authentication == null || !(authentication.getPrincipal() instanceof RagAccessPrincipal principal)
                || !isWithin(principal.environments(), environment)
                || !isWithin(principal.services(), service)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "RAG scope is not authorized");
        }
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toUnmodifiableSet());
        Set<String> roles = authorities.stream().filter(SOURCE_ROLES::contains).collect(Collectors.toUnmodifiableSet());
        if (!authorities.contains(SYNTHETIC_ROLE) || roles.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Synthetic RAG access is required");
        }
        return new VerifiedIdentity(environment, service, roles);
    }

    private boolean isWithin(Set<String> allowed, String requested) {
        return !requested.isBlank() && (allowed.contains("*") || allowed.contains(requested));
    }
}
