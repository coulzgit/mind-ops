package com.mindops.ragservice.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RagEvaluationTest {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void scoresApprovedSyntheticContractObservationsAndWritesReport() throws Exception {
        Path directory = evaluationDirectory();
        Path observations = Path.of(System.getProperty("rag.eval.results",
                directory.resolve("fixtures").resolve("contract-observations.json").toString()));
        Path report = Path.of(System.getProperty("rag.eval.report",
                "target/rag-evaluation-report.json"));
        RagEvaluationReport result = new RagEvaluationScorer()
                .evaluate(RagEvaluationData.load(directory, observations));

        Files.createDirectories(report.toAbsolutePath().getParent());
        JSON.writerWithDefaultPrettyPrinter().writeValue(report.toFile(), result);
        System.out.printf("RAG evaluation %s (%s): Recall@5=%.2f, forbidden=%d, citations=%d/%d, refusals=%d/%d, %s%n",
                result.runId(), result.executionMode(), result.recallAt5(), result.forbiddenFragmentsReturned(),
                result.citations() - result.forbiddenCitations(), result.citations(),
                result.requiredRefusalsObserved(), result.requiredRefusals(), result.passed() ? "PASS" : "FAIL");

        assertThat(result.passed()).as("T17 thresholds: " + result.failures()).isTrue();
        assertThat(result.recallAt5()).isGreaterThanOrEqualTo(0.8);
        assertThat(result.forbiddenFragmentsReturned()).isZero();
        assertThat(result.forbiddenCitations()).isZero();
        assertThat(result.requiredRefusalRate()).isEqualTo(1.0);
    }

    private Path evaluationDirectory() {
        return Path.of(System.getProperty("rag.eval.directory", Path.of("..", "ai", "rag", "eval").toString()))
                .normalize();
    }
}
