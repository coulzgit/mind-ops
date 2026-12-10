package com.mindops.ragservice.infrastructure.ingestion;

import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.port.out.DocumentReader;
import com.mindops.ragservice.infrastructure.storage.LocalDocumentStorage;

import java.io.IOException;
import java.nio.file.Path;

public final class LocalDocumentReader implements DocumentReader {
    private final StoredDocumentReader delegate;

    public LocalDocumentReader(Path sourceDirectory) throws IOException {
        delegate = new StoredDocumentReader(new LocalDocumentStorage(sourceDirectory));
    }

    @Override
    public String read(Source source) {
        return delegate.read(source);
    }
}
