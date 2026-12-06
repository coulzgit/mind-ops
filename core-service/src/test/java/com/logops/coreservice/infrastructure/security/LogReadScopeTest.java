package com.logops.coreservice.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogReadScopeTest {
    @Test
    void requiresBothDimensionsAndHonorsExplicitWildcards() {
        var scope = new LogReadScope(Set.of("dev"), Set.of("api"));
        assertTrue(scope.allows("dev", "api"));
        assertFalse(scope.allows("prod", "api"));
        assertFalse(scope.allows("dev", "other"));
        assertFalse(new LogReadScope(Set.of("*"), Set.of()).allows("dev", "api"));
        assertTrue(new LogReadScope(Set.of("*"), Set.of("api")).allows("prod", "api"));
        assertFalse(new LogReadScope(Set.of("*"), Set.of("*")).allows(null, "api"));
    }

    @Test
    void jwtSubjectCannotImpersonateInternalIdentity() {
        var jwt = Jwt.withTokenValue("synthetic").header("alg", "RS256")
                .subject("INTERNAL_SERVICE").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
                .claim("roles", List.of("MINDOPS_VIEWER"))
                .claim("environments", List.of("dev")).claim("services", List.of("api")).build();
        var principal = (LogReadPrincipal) new LogReadJwtConverter().convert(jwt).getPrincipal();
        assertEquals(LogReadPrincipal.Kind.USER, principal.kind());
    }
}
