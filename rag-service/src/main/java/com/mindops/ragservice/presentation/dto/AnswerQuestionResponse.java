package com.mindops.ragservice.presentation.dto;

import com.mindops.ragservice.application.model.AnswerCitation;
import com.mindops.ragservice.application.model.AnswerResult;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AnswerQuestionResponse(String status, String answer, List<Citation> citations) {
    public record Citation(String id, Source source) {
    }

    public record Source(String sourceId, String sourceUri, String version, LocalDate sourceDate,
                        String sha256, int startCodePoint, int endCodePoint, Instant ingestedAt) {
    }

    public static AnswerQuestionResponse from(AnswerResult result) {
        List<Citation> citations = result.citations().stream().map(AnswerQuestionResponse::citation).toList();
        return new AnswerQuestionResponse(result.status().name(), result.answer(), citations);
    }

    private static Citation citation(AnswerCitation citation) {
        var source = citation.source();
        return new Citation(citation.id(), new Source(source.sourceId(), source.sourceUri(), source.version(),
                source.sourceDate(), source.sha256(), source.startCodePoint(), source.endCodePoint(),
                source.ingestedAt()));
    }
}
