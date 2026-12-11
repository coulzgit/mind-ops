package com.mindops.ragservice.evaluation;

import com.mindops.ragservice.application.model.SearchPolicy;
import com.mindops.ragservice.application.usecase.AnswerQuestionUseCase;
import com.mindops.ragservice.application.usecase.SearchFragmentsUseCase;
import com.mindops.ragservice.infrastructure.catalog.TrustedSourceCatalog;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentSearchAdapter;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_RAG_EVALUATION", matches = "true")
class RagEvaluationLiveIntegrationTest {
    @Test
    void evaluatesSyntheticQuestionsAgainstLocalPgvectorAndGemini() throws Exception {
        Path directory = evaluationDirectory();
        RagEvaluationData approved = RagEvaluationData.load(directory,
                directory.resolve("fixtures").resolve("contract-observations.json"));
        RagEvaluationLiveSafety.validateQuestions(approved.cases());
        var catalog = new TrustedSourceCatalog(directory.resolve("fixtures").resolve("sources.tsv"));
        var datasource = new SingleConnectionDataSource(localDatabaseUrl(), required("MINDOPS_TEST_PGVECTOR_USER"),
                required("MINDOPS_TEST_PGVECTOR_PASSWORD"), true);
        try {
            JdbcTemplate jdbc = new JdbcTemplate(datasource);
            var embeddings = RagEvaluationLiveModels.embeddings();
            var fragments = RagEvaluationLiveCorpus.index(directory, jdbc, catalog, embeddings);
            var search = new SearchFragmentsUseCase(embeddings, new PgVectorFragmentSearchAdapter(jdbc), catalog,
                    new SearchPolicy(approved.topK(), 1000, true));
            var recordingSearch = new RecordingSearchFragmentsPort(search);
            var answers = new AnswerQuestionUseCase(recordingSearch, RagEvaluationLiveModels.generation(),
                    approved.topK(), 1000, 5000);
            RagEvaluationData run = RagEvaluationLiveRunner.execute(approved, recordingSearch, answers, fragments);
            RagEvaluationLiveRunner.writeRun(run);
            RagEvaluationReport report = new RagEvaluationScorer().evaluate(run);
            RagEvaluationLiveRunner.writeReport(report);
            assertThat(report.passed()).as("T17 thresholds: " + report.failures()).isTrue();
        } finally {
            datasource.destroy();
        }
    }

    private Path evaluationDirectory() {
        return Path.of(System.getProperty("rag.eval.directory", Path.of("..", "ai", "rag", "eval").toString()))
                .normalize();
    }

    private String localDatabaseUrl() {
        String url = required("MINDOPS_TEST_PGVECTOR_URL");
        assertThat(url).matches("jdbc:postgresql://(localhost|127\\.0\\.0\\.1):[0-9]+/[a-zA-Z0-9_]+");
        return url;
    }

    private String required(String name) {
        String value = System.getenv(name);
        assertThat(value).as(name).isNotBlank();
        return value;
    }
}
