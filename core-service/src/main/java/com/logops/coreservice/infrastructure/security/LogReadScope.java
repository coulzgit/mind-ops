package com.logops.coreservice.infrastructure.security;

import java.util.Set;

public record LogReadScope(Set<String> environments, Set<String> services) {
    public LogReadScope {
        environments = Set.copyOf(environments);
        services = Set.copyOf(services);
    }

    public boolean isConfigured() {
        return !environments.isEmpty() && !services.isEmpty();
    }

    public boolean allows(String environment, String service) {
        return isConfigured() && matches(environments, environment) && matches(services, service);
    }

    private boolean matches(Set<String> permitted, String value) {
        return value != null && !value.isBlank()
                && (permitted.contains("*") || permitted.contains(value));
    }
}
