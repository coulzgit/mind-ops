package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.infrastructure.persistence.repository.LogReadJpaRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JpaLogReadRepositoryTest {
    @Test
    void returnsEmptyWhenTheEventIsOutsideTheScope() {
        var events = mock(LogReadJpaRepository.class);
        var repository = new JpaLogReadRepository(events);
        var scope = new Scope(Set.of("dev"), Set.of("api"));
        var id = UUID.randomUUID();
        when(events.findAllowed(id, false, scope.environments(), false, scope.services()))
                .thenReturn(Optional.empty());

        assertTrue(repository.detail(scope, id).isEmpty());
        verify(events).findAllowed(id, false, scope.environments(), false, scope.services());
    }
}
