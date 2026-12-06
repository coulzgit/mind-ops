package com.logops.logservice.application.usecase;

import com.logops.logservice.application.model.LogReadModels.Detail;
import com.logops.logservice.application.model.LogReadModels.Page;
import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.application.port.in.ReadLogsPort;
import com.logops.logservice.application.port.out.LogReadRepositoryPort;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ReadLogsUseCase implements ReadLogsPort {
    private final LogReadRepositoryPort repository;

    public ReadLogsUseCase(LogReadRepositoryPort repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public Page list(Scope scope, int page, int size) {
        Objects.requireNonNull(scope);
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        return repository.list(scope, page, size);
    }

    @Override
    public Optional<Detail> detail(Scope scope, UUID id) {
        return repository.detail(Objects.requireNonNull(scope), Objects.requireNonNull(id));
    }
}
