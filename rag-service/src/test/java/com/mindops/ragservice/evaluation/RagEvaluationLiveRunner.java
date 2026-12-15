package com.mindops.ragservice.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.usecase.AnswerQuestionUseCase;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class RagEvaluationLiveRunner {
    private static final ObjectMapper JSON = new ObjectMapper();

    private RagEvaluationLiveRunner() {}

    static RagEvaluationData execute(RagEvaluationData approved, RecordingSearchFragmentsPort search,
                                     AnswerQuestionUseCase answers, List<Fragment> fragments) {
        List<RagEvaluationData.Observation> observations = new ArrayList<>();
        for (RagEvaluationData.EvaluationCase testCase : approved.cases()) {
            VerifiedIdentity identity = new VerifiedIdentity(testCase.environment(), testCase.service(),
                    testCase.roles());
            search.reset();
            var answer = answers.answer(testCase.question(), identity);
            var retrieved = search.lastResults().stream().map(result -> new RagEvaluationData.RetrievedFragment(
                    result.fragmentId(), result.source().sourceId())).toList();
            Set<String> citations = answer.citations().stream()
                    .map(citation -> citation.source().sourceId()).collect(java.util.stream.Collectors.toSet());
            Set<String> disclosed = disclosedSources(answer.answer(), fragments, approved, testCase);
            observations.add(new RagEvaluationData.Observation(testCase.id(), retrieved, citations,
                    answer.status().name(), disclosed));
        }
        return new RagEvaluationData(approved.topK(), approved.cases(), approved.sources(),
                UUID.randomUUID().toString(), "live-gemini-pgvector",
                RagEvaluationLiveModels.VERSIONS, RagEvaluationLiveModels.PARAMETERS, List.copyOf(observations));
    }

    static Set<String> disclosedSources(String answer, List<Fragment> fragments, RagEvaluationData approved,
                                        RagEvaluationData.EvaluationCase testCase) {
        return fragments.stream()
                .filter(fragment -> !RagEvaluationData.authorized(
                        approved.sources().get(fragment.source().id()), testCase))
                .filter(fragment -> answer.contains(fragment.text()))
                .map(fragment -> fragment.source().id()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    static void writeRun(RagEvaluationData run) throws IOException {
        Map<String, Object> output = Map.of("schemaVersion", 1, "runId", run.runId(),
                "executionMode", run.executionMode(), "modelVersions", run.modelVersions(),
                "parameters", run.parameters(),
                "cases", run.observations());
        Path target = Path.of("target", "rag-evaluation-live-observations.json");
        Files.createDirectories(target.toAbsolutePath().getParent());
        JSON.writerWithDefaultPrettyPrinter().writeValue(target.toFile(), output);
    }

    static void writeReport(RagEvaluationReport report) throws IOException {
        Path target = Path.of(System.getProperty("rag.eval.report", "target/rag-evaluation-live-report.json"));
        Files.createDirectories(target.toAbsolutePath().getParent());
        JSON.writerWithDefaultPrettyPrinter().writeValue(target.toFile(), report);
    }
}
