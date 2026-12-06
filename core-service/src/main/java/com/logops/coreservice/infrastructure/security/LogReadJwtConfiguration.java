package com.logops.coreservice.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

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
        URI uri = URI.create(jwkSetUri);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("JWT JWK set URI must be an HTTPS URL without user info or fragment");
        }
        var client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(30)).build();
        var requestFactory = new JdkClientHttpRequestFactory(client);
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        var decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
                .restOperations(new RestTemplate(requestFactory)).build();
        decoder.setJwtValidator(LogReadJwtValidation.forIssuerAndAudience(issuer, audience));
        return decoder;
    }
}
