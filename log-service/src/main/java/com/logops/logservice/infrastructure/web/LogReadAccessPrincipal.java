package com.logops.logservice.infrastructure.web;

import java.util.Set;

public interface LogReadAccessPrincipal {
    Set<String> environments();

    Set<String> services();
}
