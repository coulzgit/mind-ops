package com.mindops.ragservice.infrastructure.web;

import java.util.Set;

public interface RagAccessPrincipal {
    Set<String> environments();

    Set<String> services();
}
