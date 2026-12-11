package com.mindops.ragservice.infrastructure.catalog;

import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.port.out.SourceCatalog;
import com.mindops.ragservice.application.port.out.SourceDirectory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class TrustedSourceCatalog implements SourceCatalog, SourceDirectory {
    private final Map<String, Source> sources;

    public TrustedSourceCatalog(Path trustedManifest) throws IOException {
        Map<String, Source> loaded = new HashMap<>();
        Set<String> uris = new java.util.HashSet<>();
        for (String line : Files.readAllLines(trustedManifest, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split("\\|", -1);
            if (fields.length != 8) {
                throw new IllegalArgumentException("Invalid trusted source configuration");
            }
            Set<String> roles = Arrays.stream(fields[6].split(",", -1)).collect(Collectors.toUnmodifiableSet());
            Source source = new Source(fields[0], fields[1], fields[2],
                    fields[3].equals("-") ? null : LocalDate.parse(fields[3]),
                    fields[4], fields[5], roles, fields[7]);
            if (loaded.putIfAbsent(source.id(), source) != null || !uris.add(source.uri())) {
                throw new IllegalArgumentException("Ambiguous trusted source configuration");
            }
        }
        if (loaded.isEmpty()) {
            throw new IllegalArgumentException("Empty trusted source configuration");
        }
        sources = Map.copyOf(loaded);
    }

    @Override
    public Optional<Source> find(String id) {
        return Optional.ofNullable(id == null ? null : sources.get(id));
    }

    @Override
    public List<Source> allSources() {
        return List.copyOf(sources.values());
    }
}
