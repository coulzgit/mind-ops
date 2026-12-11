package com.mindops.ragservice.presentation.dto;

import com.mindops.ragservice.application.model.AnswerCitation;
import com.mindops.ragservice.application.model.AnswerResult;
import com.mindops.ragservice.application.model.SourceReference;
import java.util.List;

public record AnswerQuestionResponse(String status, String answer, List<Citation> citations) {
    public record Citation(String id, SourceReference source) {
    }

    public static AnswerQuestionResponse from(AnswerResult result) {
        List<Citation> citations = result.citations().stream().map(AnswerQuestionResponse::citation).toList();
        return new AnswerQuestionResponse(result.status().name(), result.answer(), citations);
    }

    private static Citation citation(AnswerCitation citation) {
        return new Citation(citation.id(), citation.source());
    }
}
