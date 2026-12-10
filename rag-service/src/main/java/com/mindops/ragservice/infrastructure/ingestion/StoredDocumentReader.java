package com.mindops.ragservice.infrastructure.ingestion;

import com.mindops.ragservice.application.exception.IngestionException;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.port.out.DocumentReader;
import com.mindops.ragservice.application.port.out.DocumentStorage;
import com.mindops.ragservice.infrastructure.config.IngestionLimits;
import com.mindops.ragservice.infrastructure.extraction.DocumentExtractor;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class StoredDocumentReader implements DocumentReader {
    private final DocumentStorage storage;
    private final DocumentExtractor extractor;
    private final int maxFileBytes;

    public StoredDocumentReader(DocumentStorage storage) {
        this(storage, IngestionLimits.defaults());
    }

    public StoredDocumentReader(DocumentStorage storage, IngestionLimits limits) {
        this.storage = java.util.Objects.requireNonNull(storage);
        this.extractor = new DocumentExtractor(limits);
        this.maxFileBytes = limits.maxFileBytes();
    }

    @Override
    public String read(Source source) {
        String fileName = source.uri();
        try (InputStream input = storage.open(fileName)) {
            byte[] data = input.readNBytes(maxFileBytes + 1);
            if (data.length > maxFileBytes) {
                throw new IngestionException(IngestionException.Reason.LIMIT_EXCEEDED);
            }
            if (!digest(data).equals(source.sha256())) {
                throw new IngestionException(IngestionException.Reason.INVALID_DOCUMENT);
            }
            return extractor.extract(fileName, data);
        } catch (IOException e) {
            throw new IngestionException(IngestionException.Reason.INVALID_DOCUMENT);
        }
    }

    private String digest(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }
}
