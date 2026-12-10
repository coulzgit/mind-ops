package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.IngestAndIndexDocumentPort;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.in.IndexFragmentsPort;
import java.util.List;
import java.util.Objects;

public final class IngestAndIndexDocumentUseCase implements IngestAndIndexDocumentPort {
    private final IngestDocumentPort ingestion;
    private final IndexFragmentsPort indexing;

    public IngestAndIndexDocumentUseCase(IngestDocumentPort ingestion, IndexFragmentsPort indexing) {
        this.ingestion = Objects.requireNonNull(ingestion);
        this.indexing = Objects.requireNonNull(indexing);
    }

    @Override
    public List<Fragment> ingestAndIndex(String sourceId, VerifiedIdentity identity) {
        List<Fragment> fragments = ingestion.ingest(sourceId, identity);
        indexing.index(fragments);
        return fragments;
    }
}
