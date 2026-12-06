package com.logops.coreservice.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

final class InternalApiKeyFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Internal-Api-Key";
    private final String key;
    private final LogReadScope scope;

    InternalApiKeyFilter(String key, LogReadScope scope) {
        this.key = key;
        this.scope = scope;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        var keys = request.getHeaders(HEADER);
        if (!keys.hasMoreElements()) {
            chain.doFilter(request, response);
            return;
        }
        String supplied = keys.nextElement();
        if (keys.hasMoreElements() || request.getHeader("Authorization") != null
                || key.isBlank() || !constantTimeEquals(key, supplied)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        var principal = new LogReadPrincipal("INTERNAL_SERVICE", LogReadPrincipal.Kind.INTERNAL_SERVICE, scope);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("INTERNAL_SERVICE")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        chain.doFilter(request, response);
    }

    private boolean constantTimeEquals(String expected, String supplied) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8));
    }
}
