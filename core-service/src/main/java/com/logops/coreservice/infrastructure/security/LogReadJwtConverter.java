package com.logops.coreservice.infrastructure.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class LogReadJwtConverter implements Converter<Jwt, UsernamePasswordAuthenticationToken> {
    private static final Set<String> ROLES =
            Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN", "MINDOPS_RAG_SYNTHETIC");

    @Override
    public UsernamePasswordAuthenticationToken convert(Jwt jwt) {
        var roles = stringSet(jwt.getClaims().get("roles"));
        var scope = new LogReadScope(stringSet(jwt.getClaims().get("environments")),
                stringSet(jwt.getClaims().get("services")));
        var authorities = roles.stream().filter(ROLES::contains)
                .map(SimpleGrantedAuthority::new).toList();
        return UsernamePasswordAuthenticationToken.authenticated(
                new LogReadPrincipal(jwt.getSubject(), LogReadPrincipal.Kind.USER, scope), null, authorities);
    }

    static Set<String> stringSet(Object claim) {
        if (!(claim instanceof List<?> values) || values.isEmpty()
                || values.stream().anyMatch(value -> !(value instanceof String text)
                || text.isBlank() || !text.equals(text.trim()))) {
            return Set.of();
        }
        return values.stream().map(String.class::cast).collect(Collectors.toUnmodifiableSet());
    }
}
