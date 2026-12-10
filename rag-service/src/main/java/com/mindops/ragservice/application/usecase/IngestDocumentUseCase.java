package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.IngestionException;
import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.out.DocumentReader;
import com.mindops.ragservice.application.port.out.SourceCatalog;
import com.mindops.ragservice.application.service.SecretDetector;
import com.mindops.ragservice.application.service.TextChunker;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class IngestDocumentUseCase implements IngestDocumentPort {
    private final SourceCatalog catalog;
    private final DocumentReader reader;
    private final SecretDetector detector;
    private final TextChunker chunker;
    private final Clock clock;

    public IngestDocumentUseCase(SourceCatalog catalog, DocumentReader reader, SecretDetector detector,
                          TextChunker chunker, Clock clock) {
        this.catalog = Objects.requireNonNull(catalog);
        this.reader = Objects.requireNonNull(reader);
        this.detector = Objects.requireNonNull(detector);
        this.chunker = Objects.requireNonNull(chunker);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public List<Fragment> ingest(String sourceId, VerifiedIdentity identity) {
        Source source = catalog.find(sourceId)
                .orElseThrow(() -> new IngestionException(IngestionException.Reason.UNKNOWN_SOURCE));
        if (identity == null || !source.environment().equals(identity.environment())
                || !source.service().equals(identity.service())
                || source.roles().stream().noneMatch(identity.roles()::contains)) {
            throw new IngestionException(IngestionException.Reason.ACCESS_DENIED, source.id());
        }
        try {
            return transform(source);
        } catch (IngestionException e) {
            throw new IngestionException(e.reason(), source.id());
        }
    }

    private List<Fragment> transform(Source source) {
        String text = reader.read(source);
        if (text == null || text.isBlank()) {
            throw new IngestionException(IngestionException.Reason.INVALID_DOCUMENT);
        }
        detector.verify(text);
        Instant now = clock.instant();
        return chunker.split(text).stream()
                .map(chunk -> new Fragment(source.id() + ":" + source.version() + ":" + chunk.start(),
                        chunk.text(), source, chunk.start(), chunk.end(), now))
                .toList();
    }
}
