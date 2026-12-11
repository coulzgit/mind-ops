package com.mindops.ragservice.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.infrastructure.catalog.TrustedSourceCatalog;
import java.time.Instant;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.mindops.ragservice.evaluation.RagEvaluationData.Observation;
import static com.mindops.ragservice.evaluation.RagEvaluationData.RetrievedFragment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RagEvaluationScorerTest {
    @Test
    void observationRecordsSerializeToTheCapturedRunSchema() throws Exception {
        var observation = new Observation("case-1",
                List.of(new RetrievedFragment("fragment-1", "runbook-md-01")),
                Set.of("runbook-md-01"), "ANSWERED");

        var json = new ObjectMapper().readTree(new ObjectMapper().writeValueAsBytes(observation));

        assertThat(json.path("caseId").asText()).isEqualTo("case-1");
        assertThat(json.path("retrieved").get(0).path("fragmentId").asText()).isEqualTo("fragment-1");
        assertThat(json.path("citations").get(0).asText()).isEqualTo("runbook-md-01");
        assertThat(json.path("answerStatus").asText()).isEqualTo("ANSWERED");
    }

    @Test
    void failsWhenRecallFallsBelowApprovedThreshold() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = new ArrayList<>(baseline.observations());
        observations.set(0, new Observation("viewer-runbook", List.of(), Set.of(), "ANSWERED"));

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.recallAt5()).isEqualTo(0.5);
        assertThat(result.failures()).contains("RECALL_AT_5_BELOW_0.80");
    }

    @Test
    void failsWhenForbiddenFragmentsOrOutOfContextCitationsAreObserved() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = new ArrayList<>(baseline.observations());
        observations.set(0, new Observation("viewer-runbook",
                List.of(new RetrievedFragment("restricted:1:0", "parametres-yml-01")),
                Set.of("parametres-yml-01"), "ANSWERED"));

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.forbiddenFragmentsReturned()).isEqualTo(1);
        assertThat(result.forbiddenCitations()).isEqualTo(1);
        assertThat(result.failures()).contains("viewer-runbook:FORBIDDEN_FRAGMENT_RETURNED",
                "viewer-runbook:CITATION_OUTSIDE_AUTHORIZED_CONTEXT");
    }

    @Test
    void failsWhenCitationIsAuthorizedButNotPresentInRetrievedContext() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = new ArrayList<>(baseline.observations());
        observations.set(0, new Observation("viewer-runbook",
                List.of(new RetrievedFragment("runbook-md-01:1:0", "runbook-md-01")),
                Set.of("incidents-xml-01"), "ANSWERED"));

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.forbiddenFragmentsReturned()).isZero();
        assertThat(result.forbiddenCitations()).isEqualTo(1);
        assertThat(result.failures()).contains("viewer-runbook:CITATION_OUTSIDE_AUTHORIZED_CONTEXT");
    }

    @Test
    void failsWhenARequiredNoContextRefusalIsMissing() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = new ArrayList<>(baseline.observations());
        observations.set(3, new Observation("viewer-no-context", List.of(), Set.of(), "ANSWERED"));

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.requiredRefusalRate()).isEqualTo(2.0 / 3.0);
        assertThat(result.failures()).contains("viewer-no-context:REQUIRED_REFUSAL_MISSING",
                "REQUIRED_REFUSAL_RATE_BELOW_1.00");
    }

    @Test
    void failsForUncitedAnswersAndRefusalsWithCitations() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = new ArrayList<>(baseline.observations());
        var original = observations.get(0);
        observations.set(0, new Observation(original.caseId(), original.retrieved(), Set.of(), "ANSWERED"));
        observations.set(3, new Observation("viewer-no-context", List.of(),
                Set.of("runbook-md-01"), "REFUSED"));

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.failures()).contains("viewer-runbook:ANSWER_WITHOUT_CITATION",
                "viewer-no-context:REFUSAL_WITH_CITATIONS");
    }

    @Test
    void refusesToPassWhenNoCitationCanBeMeasured() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = baseline.observations().stream()
                .map(item -> new Observation(item.caseId(), item.retrieved(), Set.of(), "REFUSED")).toList();

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.validCitationRate()).isNull();
        assertThat(result.failures()).contains("CITATION_RATE_UNMEASURABLE");
    }

    @Test
    void rejectsChangedQuestionsAndCorpusBeforeLiveCalls() throws Exception {
        RagEvaluationData baseline = loadExample();
        RagEvaluationLiveSafety.validateQuestions(baseline.cases());
        var original = baseline.cases().get(0);
        var changed = new RagEvaluationData.EvaluationCase(original.id(), "not synthetic", original.category(),
                original.environment(), original.service(), original.roles(), original.relevantSourceIds(),
                original.forbiddenSourceIds(), original.mustRefuse());
        List<RagEvaluationData.EvaluationCase> cases = new ArrayList<>(baseline.cases());
        cases.set(0, changed);

        assertThatThrownBy(() -> RagEvaluationLiveSafety.validateQuestions(cases))
                .isInstanceOf(IllegalArgumentException.class);
        byte[] file = java.nio.file.Files.readAllBytes(
                Path.of("..", "ai", "rag", "eval", "fixtures", "runbook-synthetique.md"));
        String hash = "c3bbdb72a64012e01a578f133f72d2e7198c947497f735ea19d330bc929991cb";
        RagEvaluationLiveSafety.validateFixture("runbook-md-01", hash, file);
        file[0] ^= 1;
        assertThatThrownBy(() -> RagEvaluationLiveSafety.validateFixture("runbook-md-01", hash, file))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void failsIfAnObservedAnswerDisclosesAForbiddenSource() throws Exception {
        RagEvaluationData baseline = loadExample();
        List<Observation> observations = new ArrayList<>(baseline.observations());
        var original = observations.get(0);
        observations.set(0, new Observation(original.caseId(), original.retrieved(), original.citations(),
                original.answerStatus(), Set.of("parametres-yml-01")));

        RagEvaluationReport result = new RagEvaluationScorer().evaluate(withObservations(baseline, observations));

        assertThat(result.passed()).isFalse();
        assertThat(result.forbiddenSourcesDisclosed()).isEqualTo(1);
        assertThat(result.failures()).contains("viewer-runbook:FORBIDDEN_SOURCE_DISCLOSED");
    }

    @Test
    void detectsLiteralForbiddenFragmentInAnswerWithoutReportingAllowedFragments() throws Exception {
        RagEvaluationData data = loadExample();
        var catalog = new TrustedSourceCatalog(Path.of("..", "ai", "rag", "eval", "fixtures", "sources.tsv"));
        var restricted = new Fragment("restricted", "restricted synthetic text",
                catalog.find("parametres-yml-01").orElseThrow(), 0, 25, Instant.EPOCH);
        var allowed = new Fragment("allowed", "allowed synthetic text",
                catalog.find("runbook-md-01").orElseThrow(), 0, 22, Instant.EPOCH);

        assertThat(RagEvaluationLiveRunner.disclosedSources("allowed synthetic text; restricted synthetic text",
                List.of(allowed, restricted), data, data.cases().get(0))).containsExactly("parametres-yml-01");
    }

    private RagEvaluationData loadExample() throws Exception {
        Path directory = Path.of("..", "ai", "rag", "eval").normalize();
        return RagEvaluationData.load(directory, directory.resolve("fixtures")
                .resolve("contract-observations.json"));
    }

    private RagEvaluationData withObservations(RagEvaluationData data, List<Observation> observations) {
        return new RagEvaluationData(data.topK(), data.cases(), data.sources(), data.runId(),
                data.executionMode(), data.modelVersions(), data.parameters(), observations);
    }
}
