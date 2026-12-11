package com.logops.coreservice.infrastructure.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "MINDOPS_INTERNAL_API_KEY=synthetic-test-key",
        "MINDOPS_INTERNAL_ENVIRONMENTS=dev",
        "MINDOPS_INTERNAL_SERVICES=api"
})
@ActiveProfiles("test")
@Import(LogReadSecurityTest.TestBeans.class)
class LogReadSecurityTest {
    private static final String ISSUER = "https://issuer.example.test";
    private static final String AUDIENCE = "mindops-test";
    private static final KeyPair KEYS = generateKeyPair();

    @LocalServerPort
    private int port;

    @Test
    void permitsAuthorizedJwtRolesAndScopes() throws Exception {
        for (String role : List.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN")) {
            assertEquals(200, get("/api/logs/security-test", jwt(role, List.of("dev"), List.of("api")), null));
        }
        assertEquals(200, get("/api/logs/security-test", jwt("MINDOPS_VIEWER", List.of("*"), List.of("api")), null));
        assertEquals(404, get("/api/logs/security-other", jwt("MINDOPS_VIEWER", List.of("dev"), List.of("api")), null));
    }

    @Test
    void rejectsMissingRolesAndUnconfiguredScopes() throws Exception {
        assertEquals(403, get("/api/logs", jwt("OTHER", List.of("dev"), List.of("api")), null));
        assertEquals(403, get("/api/logs", jwt("MINDOPS_RAG_SYNTHETIC", List.of("dev"), List.of("api")), null));
        assertEquals(403, get("/api/logs", jwt("MINDOPS_VIEWER", List.of(), List.of("api")), null));
        assertEquals(403, get("/api/logs", jwt("MINDOPS_VIEWER", List.of("dev"), List.of()), null));
        assertEquals(404, get("/api/logs/security-test", jwt("MINDOPS_VIEWER", List.of("prod"), List.of("api")), null));
        assertEquals(404, get("/api/logs/security-test", jwt("MINDOPS_VIEWER", List.of("dev"), List.of("other")), null));
    }

    @Test
    void ragApiRequiresTheSyntheticJwtRoleAndDoesNotAcceptTheInternalApiKey() throws Exception {
        assertEquals(401, request("POST", "/api/rag/answers", null, null));
        assertEquals(403, request("POST", "/api/rag/answers",
                jwt("MINDOPS_VIEWER", List.of("dev"), List.of("api")), null));
        assertEquals(404, request("POST", "/api/rag/answers",
                jwt("MINDOPS_RAG_SYNTHETIC", List.of("dev"), List.of("api")), null));
        assertEquals(404, request("POST", "/api/rag/answers",
                jwtRoles(List.of("MINDOPS_VIEWER", "MINDOPS_RAG_SYNTHETIC"),
                        List.of("dev"), List.of("api")), null));
        assertEquals(401, request("POST", "/api/rag/answers", null, "synthetic-test-key"));
    }

    @Test
    void authenticatesInternalIdentityAndRejectsConflictingCredentials() throws Exception {
        assertEquals(200, get("/api/logs/security-test", null, "synthetic-test-key"));
        assertEquals(404, get("/api/logs/security-other", null, "synthetic-test-key"));
        assertEquals(401, get("/api/logs", null, "invalid"));
        assertEquals(401, get("/api/logs", null, null));
        assertEquals(401, get("/api/logs", jwt("MINDOPS_VIEWER", List.of("dev"), List.of("api")),
                "synthetic-test-key"));
    }

    @Test
    void protectedPathsAndMethodsCannotBypassAuthentication() throws Exception {
        assertEquals(401, request("GET", "/api/logs/other", null, null));
        assertEquals(401, request("HEAD", "/api/logs", null, null));
        assertEquals(401, request("GET", "/api/logs/", null, null));
        assertEquals(401, request("GET", "/api/logs/other/nested", null, null));
        assertEquals(403, request("POST", "/api/logs", null, "synthetic-test-key"));
        assertEquals(403, request("DELETE", "/api/logs/other", null, "synthetic-test-key"));
        assertEquals(401, request("GET", "/api/logs", "malformed", null));
    }

    @Test
    void validatesSignatureIssuerAudienceExpirationAndSubject() throws Exception {
        var base = claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"));
        assertEquals(401, get("/api/logs", sign(base.issuer("https://wrong.example").build(), KEYS), null));
        assertEquals(401, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .audience("wrong").build(), KEYS), null));
        assertEquals(401, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .expirationTime(Date.from(Instant.now().minusSeconds(1))).build(), KEYS), null));
        assertEquals(401, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .notBeforeTime(Date.from(Instant.now().plusSeconds(120))).build(), KEYS), null));
        assertEquals(401, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .expirationTime(null).build(), KEYS), null));
        assertEquals(401, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .subject("").build(), KEYS), null));
        assertEquals(401, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .build(), generateKeyPair()), null));
        assertEquals(403, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .claim("roles", "MINDOPS_VIEWER").build(), KEYS), null));
        assertEquals(403, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .claim("environments", "dev").build(), KEYS), null));
        assertEquals(403, get("/api/logs", sign(claims("MINDOPS_VIEWER", List.of("dev"), List.of("api"))
                .claim("services", List.of("api", " ")).build(), KEYS), null));
    }

    private int get(String path, String token, String key) throws Exception {
        return request("GET", path, token, key);
    }

    private int request(String method, String path, String token, String key) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (key != null) {
            request.header("X-Internal-Api-Key", key);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private String jwt(String role, List<String> environments, List<String> services) throws Exception {
        return sign(claims(role, environments, services).build(), KEYS);
    }

    private String jwtRoles(List<String> roles, List<String> environments, List<String> services) throws Exception {
        return sign(new JWTClaimsSet.Builder().issuer(ISSUER).audience(AUDIENCE).subject("user-test")
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("roles", roles).claim("environments", environments).claim("services", services).build(), KEYS);
    }

    private JWTClaimsSet.Builder claims(String role, List<String> environments, List<String> services) {
        return new JWTClaimsSet.Builder().issuer(ISSUER).audience(AUDIENCE).subject("user-test")
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("roles", List.of(role)).claim("environments", environments).claim("services", services);
    }

    private String sign(JWTClaimsSet claims, KeyPair pair) throws Exception {
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner((RSAPrivateKey) pair.getPrivate()));
        return jwt.serialize();
    }

    private static KeyPair generateKeyPair() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("Cannot create test signing keys", exception);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestBeans {
        @Bean
        @Primary
        JwtDecoder testJwtDecoder() {
            var decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
            decoder.setJwtValidator(LogReadJwtValidation.forIssuerAndAudience(ISSUER, AUDIENCE));
            return decoder;
        }

        @Bean
        TestController testController() {
            return new TestController();
        }
    }

    @RestController
    static class TestController {
        @GetMapping("/api/logs/security-test")
        String permitted(Authentication authentication) {
            return check(authentication, "dev", "api");
        }

        @GetMapping("/api/logs/security-other")
        String forbidden(Authentication authentication) {
            return check(authentication, "prod", "api");
        }

        private String check(Authentication authentication, String environment, String service) {
            if (!(authentication.getPrincipal() instanceof LogReadPrincipal principal)
                    || !principal.scope().allows(environment, service)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return "ok";
        }
    }
}
