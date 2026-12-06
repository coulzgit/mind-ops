package com.logops.logservice.application.port.out;

import com.logops.logservice.application.model.LogReadModels.Detail;
import com.logops.logservice.application.model.LogReadModels.Page;
import com.logops.logservice.application.model.LogReadModels.Scope;

import java.util.Optional;
import java.util.UUID;

public interface LogReadRepositoryPort {
    Page list(Scope scope, int page, int size);

    Optional<Detail> detail(Scope scope, UUID id);
}
