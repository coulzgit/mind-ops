package com.mindops.ragservice.application.port.out;

import com.mindops.ragservice.application.model.Source;
import java.util.Optional;

public interface SourceCatalog {
    Optional<Source> find(String id);
}
