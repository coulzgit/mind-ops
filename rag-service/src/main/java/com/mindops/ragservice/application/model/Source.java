package com.mindops.ragservice.application.model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

public record Source(String id, String uri, String version, LocalDate sourceDate,
                     String environment, String service, Set<String> roles, String sha256) {
    public Source {
        if (id == null || !id.matches("[a-z0-9-]{1,80}")
                || uri == null || !uri.matches("[a-z0-9](?:[a-z0-9._-]{0,98}[a-z0-9])?")
                || version == null || !version.matches("[a-zA-Z0-9._-]{1,80}")
                || environment == null || environment.isBlank()
                || service == null || service.isBlank()
                || sha256 == null || !sha256.matches("[a-f0-9]{64}")
                || roles == null || roles.isEmpty()
                || !Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN").containsAll(roles)) {
            throw new IllegalArgumentException("Invalid trusted source configuration");
        }
        roles = Set.copyOf(roles);
        Objects.requireNonNull(environment);
    }
}
