package com.mindops.ragservice.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class IngestDocument {
    private final SourceCatalog catalog;
    private final DocumentReader reader;
    private final SecretDetector detector;
    private final TextChunker chunker;
    private final Clock clock;

    public IngestDocument(SourceCatalog catalog, DocumentReader reader, SecretDetector detector,
                          TextChunker chunker, Clock clock) {
        this.catalog = Objects.requireNonNull(catalog);
        this.reader = Objects.requireNonNull(reader);
        this.detector = Objects.requireNonNull(detector);
        this.chunker = Objects.requireNonNull(chunker);
        this.clock = Objects.requireNonNull(clock);
    }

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
