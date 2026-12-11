package com.logops.coreservice.infrastructure.security;

import com.logops.logservice.infrastructure.web.LogReadAccessPrincipal;
import com.mindops.ragservice.infrastructure.web.RagAccessPrincipal;

import java.security.Principal;
import java.util.Set;

public record LogReadPrincipal(String name, Kind kind, LogReadScope scope)
        implements Principal, LogReadAccessPrincipal, RagAccessPrincipal {
    public enum Kind {
        USER, INTERNAL_SERVICE
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Set<String> environments() {
        return scope.environments();
    }

    @Override
    public Set<String> services() {
        return scope.services();
    }
}
