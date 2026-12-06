package com.logops.coreservice.infrastructure.security;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

import java.time.Duration;

public final class LogReadJwtValidation {
    private LogReadJwtValidation() {
    }

    public static OAuth2TokenValidator<Jwt> forIssuerAndAudience(String issuer, String audience) {
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(issuer),
                jwt -> validRequiredClaims(jwt, audience));
    }

    private static OAuth2TokenValidatorResult validRequiredClaims(Jwt jwt, String audience) {
        if (jwt.getSubject() == null || jwt.getSubject().isBlank()
                || jwt.getExpiresAt() == null || jwt.getAudience() == null
                || !jwt.getAudience().contains(audience)) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Required token claims are invalid", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
