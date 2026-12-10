package com.mindops.ragservice.application.model;

import java.util.Set;

/** Identity must be supplied by an authenticated, trusted caller, not from document metadata. */
public record VerifiedIdentity(String environment, String service, Set<String> roles) {
    public VerifiedIdentity {
        if (environment == null || environment.isBlank() || service == null || service.isBlank()
                || roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException("Invalid identity");
        }
        roles = Set.copyOf(roles);
    }
}
