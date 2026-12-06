package com.logops.coreservice.infrastructure.security;

import java.security.Principal;

public record LogReadPrincipal(String name, Kind kind, LogReadScope scope) implements Principal {
    public enum Kind {
        USER, INTERNAL_SERVICE
    }

    @Override
    public String getName() {
        return name;
    }
}
