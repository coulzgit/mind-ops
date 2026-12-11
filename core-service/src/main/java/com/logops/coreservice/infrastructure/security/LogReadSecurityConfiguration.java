package com.logops.coreservice.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class LogReadSecurityConfiguration {
    private static final Set<String> LOG_READ_AUTHORITIES =
            Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN", "INTERNAL_SERVICE");

    @Bean
    @Order(0)
    SecurityFilterChain logCollectionSecurity(HttpSecurity http) throws Exception {
        http.securityMatcher(request -> "POST".equals(request.getMethod())
                        && "/api/logs/collect".equals(request.getServletPath()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @Order(1)
    SecurityFilterChain logApiSecurity(HttpSecurity http, JwtDecoder decoder,
            @Value("${MINDOPS_INTERNAL_API_KEY:}") String key,
            @Value("${MINDOPS_INTERNAL_ENVIRONMENTS:}") String environments,
            @Value("${MINDOPS_INTERNAL_SERVICES:}") String services) throws Exception {
        var scope = new LogReadScope(configuredValues(environments), configuredValues(services));
        http.securityMatcher("/api/logs", "/api/logs/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/api/logs", "/api/logs/**")
                        .access((authentication, context) -> readDecision(authentication.get()))
                        .requestMatchers(HttpMethod.HEAD, "/api/logs", "/api/logs/**")
                        .access((authentication, context) -> readDecision(authentication.get()))
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(decoder)
                        .jwtAuthenticationConverter(new LogReadJwtConverter())))
                .addFilterBefore(new InternalApiKeyFilter(key, scope), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain ragApiSecurity(HttpSecurity http, JwtDecoder decoder) throws Exception {
        http.securityMatcher("/api/rag", "/api/rag/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/rag/answers")
                        .hasAuthority("MINDOPS_RAG_SYNTHETIC")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(decoder)
                        .jwtAuthenticationConverter(new LogReadJwtConverter())));
        return http.build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain existingEndpoints(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
        return http.build();
    }

    private static AuthorizationDecision readDecision(org.springframework.security.core.Authentication auth) {
        boolean permitted = auth != null && auth.getPrincipal() instanceof LogReadPrincipal principal
                && principal.scope().isConfigured() && auth.getAuthorities().stream()
                .anyMatch(authority -> LOG_READ_AUTHORITIES.contains(authority.getAuthority()));
        return new AuthorizationDecision(permitted);
    }

    private static Set<String> configuredValues(String values) {
        if (values.isBlank()) {
            return Set.of();
        }
        String[] parts = values.split(",", -1);
        if (Arrays.stream(parts).anyMatch(value -> value.isBlank() || !value.equals(value.trim()))) {
            return Set.of();
        }
        return Arrays.stream(parts).collect(Collectors.toUnmodifiableSet());
    }
}
