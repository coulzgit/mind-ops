package com.mindops.ragservice.infrastructure.storage;

import com.mindops.ragservice.application.port.out.DocumentStorage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class LocalDocumentStorage implements DocumentStorage {
    private final Path directory;

    public LocalDocumentStorage(Path directory) throws IOException {
        this.directory = directory.toRealPath();
        if (!Files.isDirectory(this.directory)) {
            throw new IOException("Source directory is not a directory");
        }
    }

    @Override
    public InputStream open(String key) throws IOException {
        if (key == null || !key.matches("[a-z0-9](?:[a-z0-9._-]{0,98}[a-z0-9])?")) {
            throw new IOException("Invalid storage key");
        }
        return Files.newInputStream(directory.resolve(key), StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
    }
}
