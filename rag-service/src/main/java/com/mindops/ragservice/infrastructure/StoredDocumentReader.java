package com.mindops.ragservice.infrastructure;

import com.mindops.ragservice.application.DocumentReader;
import com.mindops.ragservice.application.IngestionException;
import com.mindops.ragservice.application.Source;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class StoredDocumentReader implements DocumentReader {
    private static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
    private final DocumentStorage storage;
    private final DocumentExtractor extractor;

    public StoredDocumentReader(DocumentStorage storage) {
        this.storage = java.util.Objects.requireNonNull(storage);
        this.extractor = new DocumentExtractor();
    }

    @Override
    public String read(Source source) {
        String fileName = source.uri();
        try (InputStream input = storage.open(fileName)) {
            byte[] data = input.readNBytes(MAX_FILE_BYTES + 1);
            if (data.length > MAX_FILE_BYTES) {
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
