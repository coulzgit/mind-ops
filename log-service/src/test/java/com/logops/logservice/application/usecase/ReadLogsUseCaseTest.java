package com.logops.logservice.application.usecase;

import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.application.port.out.LogReadRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ReadLogsUseCaseTest {
    private final LogReadRepositoryPort repository = mock(LogReadRepositoryPort.class);
    private final ReadLogsUseCase useCase = new ReadLogsUseCase(repository);
    private final Scope scope = new Scope(Set.of("dev"), Set.of("api"));

    @Test
    void delegatesScopeAndPaginationToRepository() {
        useCase.list(scope, 2, 20);
        var id = UUID.randomUUID();
        useCase.detail(scope, id);
        verify(repository).list(scope, 2, 20);
        verify(repository).detail(scope, id);
    }

    @Test
    void rejectsInvalidInputsBeforeQuerying() {
        assertThrows(IllegalArgumentException.class, () -> useCase.list(scope, -1, 20));
        assertThrows(IllegalArgumentException.class, () -> useCase.list(scope, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> useCase.list(scope, 0, 101));
        assertThrows(IllegalArgumentException.class, () -> useCase.list(scope, Integer.MAX_VALUE, 2));
        assertThrows(IllegalArgumentException.class, () -> new Scope(Set.of(), Set.of("api")));
        assertThrows(NullPointerException.class, () -> useCase.detail(scope, null));
        verifyNoInteractions(repository);
    }
}
