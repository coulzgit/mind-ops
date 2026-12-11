package com.mindops.ragservice.evaluation;

import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.usecase.IndexFragmentsUseCase;
import com.mindops.ragservice.application.service.TextChunker;
import com.mindops.ragservice.infrastructure.catalog.TrustedSourceCatalog;
import com.mindops.ragservice.infrastructure.extraction.DocumentExtractor;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentIndexAdapter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;

final class RagEvaluationLiveCorpus {
    private static final Map<String, String> FIXTURE_FILES = Map.of(
            "runbook-md-01", "runbook-synthetique.md",
            "note-pdf-01", "note-technique-synthetique.pdf",
            "procedure-docx-01", "procedure-synthetique.docx",
            "incidents-xml-01", "incidents-synthetiques.xml",
            "alertes-csv-01", "alertes-synthetiques.csv",
            "parametres-yml-01", "parametres-synthetiques.yml");

    private RagEvaluationLiveCorpus() {}

    static List<Fragment> index(Path directory, JdbcTemplate jdbc, TrustedSourceCatalog catalog,
                      EmbeddingPort embeddings) throws IOException {
        createTemporaryIndex(jdbc);
        List<Fragment> fragments = loadFragments(directory, catalog);
        new IndexFragmentsUseCase(embeddings, new PgVectorFragmentIndexAdapter(jdbc,
                RagEvaluationLiveModels.DIMENSIONS)).index(fragments);
        return fragments;
    }

    private static List<Fragment> loadFragments(Path directory, TrustedSourceCatalog catalog) throws IOException {
        DocumentExtractor extractor = new DocumentExtractor();
        TextChunker chunker = new TextChunker(1000);
        List<Fragment> fragments = new ArrayList<>();
        for (Map.Entry<String, String> fixture : FIXTURE_FILES.entrySet()) {
            var source = catalog.find(fixture.getKey()).orElseThrow();
            Path file = directory.resolve("fixtures").resolve(fixture.getValue());
            byte[] bytes = Files.readAllBytes(file);
            RagEvaluationLiveSafety.validateFixture(source.id(), source.sha256(), bytes);
            String text = extractor.extract(fixture.getValue(), bytes);
            for (TextChunker.Chunk chunk : chunker.split(text)) {
                fragments.add(new Fragment(source.id() + ":" + source.version() + ":" + chunk.start(),
                        chunk.text(), source, chunk.start(), chunk.end(), Instant.now()));
            }
        }
        return List.copyOf(fragments);
    }

    private static void createTemporaryIndex(JdbcTemplate jdbc) {
        jdbc.execute("""
                CREATE TEMP TABLE rag_fragment_index (
                    id text PRIMARY KEY, content text NOT NULL, source_id text NOT NULL,
                    source_version text NOT NULL, source_date date, environment text NOT NULL,
                    service text NOT NULL, roles text[] NOT NULL, sha256 text NOT NULL,
                    start_code_point integer NOT NULL, end_code_point integer NOT NULL,
                    ingested_at timestamptz NOT NULL, embedding vector(768) NOT NULL
                )
                """);
    }
}
