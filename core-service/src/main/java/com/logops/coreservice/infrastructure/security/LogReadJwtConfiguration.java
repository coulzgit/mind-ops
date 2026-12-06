package com.logops.coreservice.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration(proxyBeanMethods = false)
class LogReadJwtConfiguration {
    @Bean
    JwtDecoder logReadJwtDecoder(
            @Value("${MINDOPS_JWT_ISSUER:}") String issuer,
            @Value("${MINDOPS_JWT_AUDIENCE:}") String audience,
            @Value("${MINDOPS_JWT_JWK_SET_URI:}") String jwkSetUri) {
        if (issuer.isBlank() || audience.isBlank() || jwkSetUri.isBlank()) {
            return token -> { throw new BadJwtException("JWT verification is not configured"); };
        }
        var decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(LogReadJwtValidation.forIssuerAndAudience(issuer, audience));
        return decoder;
    }
}
