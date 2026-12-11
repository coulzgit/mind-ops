package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.AnswerGenerationException;
import com.mindops.ragservice.application.exception.AnswerGenerationException.Reason;
import com.mindops.ragservice.application.model.AnswerResult;
import com.mindops.ragservice.application.model.SearchDataClassification;
import com.mindops.ragservice.application.model.SearchResult;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.AnswerQuestionPort;
import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import com.mindops.ragservice.application.port.out.TextGenerationPort;
import com.mindops.ragservice.application.service.AnswerResponseParser;
import java.util.List;
import java.util.Objects;

public final class AnswerQuestionUseCase implements AnswerQuestionPort {
    private final SearchFragmentsPort search;
    private final TextGenerationPort generation;
    private final int maxContextFragments;
    private final int maxQuestionCodePoints;
    private final int maxContextCodePoints;

    public AnswerQuestionUseCase(SearchFragmentsPort search, TextGenerationPort generation,
                                 int maxContextFragments, int maxQuestionCodePoints,
                                 int maxContextCodePoints) {
        this.search = Objects.requireNonNull(search);
        this.generation = Objects.requireNonNull(generation);
        if (maxContextFragments < 1 || maxContextFragments > 5
                || maxQuestionCodePoints < 1 || maxQuestionCodePoints > 1000
                || maxContextCodePoints < 1 || maxContextCodePoints > 5000) {
            throw new IllegalArgumentException("RAG generation limits exceed the approved POC bounds");
        }
        this.maxContextFragments = maxContextFragments;
        this.maxQuestionCodePoints = maxQuestionCodePoints;
        this.maxContextCodePoints = maxContextCodePoints;
    }

    @Override
    public AnswerResult answer(String question, VerifiedIdentity identity) {
        validate(question, identity);
        List<SearchResult> context = search.search(question, SearchDataClassification.SYNTHETIC,
                identity, maxContextFragments);
        if (context == null || context.size() > maxContextFragments) {
            throw new AnswerGenerationException(Reason.INVALID_RESPONSE);
        }
        if (context.isEmpty()) {
            return AnswerResponseParser.refusal();
        }
        validateContext(context);
        String response = generation.generate(AnswerResponseParser.systemInstruction(),
                AnswerResponseParser.prompt(question, context));
        return AnswerResponseParser.parse(response, context);
    }

    private void validate(String question, VerifiedIdentity identity) {
        if (identity == null || question == null || question.isBlank()
                || question.codePointCount(0, question.length()) > maxQuestionCodePoints) {
            throw new AnswerGenerationException(Reason.INVALID_REQUEST);
        }
    }

    private void validateContext(List<SearchResult> context) {
        int total = 0;
        for (SearchResult result : context) {
            if (result == null) {
                throw new AnswerGenerationException(Reason.INVALID_RESPONSE);
            }
            int fragmentLength = result.text().codePointCount(0, result.text().length());
            if (fragmentLength > 1000 || (total += fragmentLength) > maxContextCodePoints) {
                throw new AnswerGenerationException(Reason.CONTEXT_LIMIT_EXCEEDED);
            }
        }
    }

}
