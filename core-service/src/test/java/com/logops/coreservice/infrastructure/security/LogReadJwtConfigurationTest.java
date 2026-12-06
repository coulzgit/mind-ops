package com.logops.coreservice.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogReadJwtConfigurationTest {
    @Test
    void requiresAnAuthenticatedJwksTransport() {
        var configuration = new LogReadJwtConfiguration();
        assertNotNull(configuration.logReadJwtDecoder("issuer", "audience", "https://issuer.example.test/jwks"));
        for (String uri : new String[] {"http://issuer.example.test/jwks", "file:///tmp/jwks",
                "https://user@issuer.example.test/jwks", "https://issuer.example.test/jwks#fragment"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> configuration.logReadJwtDecoder("issuer", "audience", uri));
        }
    }

    @Test
    void unconfiguredDecoderFailsClosed() {
        var decoder = new LogReadJwtConfiguration().logReadJwtDecoder("", "", "");
        assertThrows(JwtException.class, () -> decoder.decode("invalid"));
    }
}
