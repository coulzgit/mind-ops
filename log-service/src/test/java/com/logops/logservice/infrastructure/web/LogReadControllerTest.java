package com.logops.logservice.infrastructure.web;

import com.logops.logservice.application.model.LogReadModels.Page;
import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.application.port.in.ReadLogsPort;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogReadControllerTest {
    private final ReadLogsPort logs = mock(ReadLogsPort.class);
    private final LogReadController controller = new LogReadController(logs);

    @Test
    void passesTheAuthenticatedScopeToTheUseCase() {
        var principal = new ScopedPrincipal(Set.of("dev"), Set.of("api"));
        var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());
        var scope = new Scope(principal.environments(), principal.services());
        when(logs.list(scope, 0, 20)).thenReturn(new Page(List.of(), 0, 20, 0));

        assertEquals(0, controller.list(authentication, null, null).totalElements());
        verify(logs).list(scope, 0, 20);
    }

    @Test
    void rejectsMissingUnexpectedOrIncompletePrincipal() {
        var unexpected = UsernamePasswordAuthenticationToken.authenticated("unknown", null, List.of());
        var noEnvironments = UsernamePasswordAuthenticationToken.authenticated(
                new ScopedPrincipal(Set.of(), Set.of("api")), null, List.of());
        var noServices = UsernamePasswordAuthenticationToken.authenticated(
                new ScopedPrincipal(Set.of("dev"), Set.of()), null, List.of());

        for (var authentication : new org.springframework.security.core.Authentication[] {
                null, unexpected, noEnvironments, noServices}) {
            var failure = assertThrows(ResponseStatusException.class,
                    () -> controller.list(authentication, null, null));
            assertEquals(HttpStatus.FORBIDDEN, failure.getStatusCode());
        }
    }

    private record ScopedPrincipal(Set<String> environments, Set<String> services)
            implements LogReadAccessPrincipal {
    }
}
