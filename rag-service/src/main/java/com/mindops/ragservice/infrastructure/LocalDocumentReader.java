package com.mindops.ragservice.infrastructure;

import com.mindops.ragservice.application.DocumentReader;
import com.mindops.ragservice.application.IngestionException;
import com.mindops.ragservice.application.Source;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class LocalDocumentReader implements DocumentReader {
    private static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
    private final Path sourceDirectory;
    private final DocumentExtractor extractor;

    public LocalDocumentReader(Path sourceDirectory) throws IOException {
        this.sourceDirectory = sourceDirectory.toRealPath();
        this.extractor = new DocumentExtractor();
    }

    @Override
    public String read(Source source) {
        String fileName = source.uri().substring(source.uri().lastIndexOf('/') + 1);
        Path file = sourceDirectory.resolve(fileName);
        try (InputStream input = Files.newInputStream(file, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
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
