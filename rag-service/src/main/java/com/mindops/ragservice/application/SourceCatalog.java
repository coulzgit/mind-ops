package com.mindops.ragservice.application;

import java.util.Optional;

public interface SourceCatalog {
    Optional<Source> find(String id);
}
