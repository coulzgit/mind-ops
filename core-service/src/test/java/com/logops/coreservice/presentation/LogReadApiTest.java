package com.logops.coreservice.presentation;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.infrastructure.persistence.entity.IncidentTicketProposalEntity;
import com.logops.logservice.infrastructure.persistence.entity.LogAnalysisEntity;
import com.logops.logservice.infrastructure.persistence.entity.LogEventEntity;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataIncidentTicketProposalRepository;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataLogAnalysisRepository;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataLogEventRepository;
import com.logops.coreservice.infrastructure.security.LogReadJwtValidation;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.json.JsonMapper;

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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "MINDOPS_INTERNAL_API_KEY=synthetic-test-key",
        "MINDOPS_INTERNAL_ENVIRONMENTS=dev",
        "MINDOPS_INTERNAL_SERVICES=api"
})
@ActiveProfiles("test")
@Import(LogReadApiTest.JwtBeans.class)
class LogReadApiTest {
    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID FORBIDDEN = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID PROPOSAL = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final Instant TIME = Instant.parse("2026-01-01T10:00:00Z");
    private static final KeyPair KEYS = keys();

    @LocalServerPort private int port;
    @Autowired private JsonMapper json;
    @Autowired private SpringDataLogEventRepository events;
    @Autowired private SpringDataLogAnalysisRepository analyses;
    @Autowired private SpringDataIncidentTicketProposalRepository proposals;

    @BeforeEach
    void seed() {
        proposals.deleteAll();
        analyses.deleteAll();
        events.deleteAll();
        events.save(event(FIRST, "dev", "api", TIME));
        events.save(event(SECOND, "dev", "api", TIME));
        events.save(event(FORBIDDEN, "prod", "api", TIME.plusSeconds(10)));
        events.save(event(UUID.fromString("00000000-0000-0000-0000-000000000004"), "dev", "other",
                TIME.plusSeconds(20)));
        analyses.save(new LogAnalysisEntity(FIRST, LogLevel.ERROR, IncidentFamily.SECURITY, IncidentSeverity.HIGH));
        proposals.save(new IncidentTicketProposalEntity(PROPOSAL, FIRST, "SECRET_SUMMARY",
                List.of("SECRET_EVIDENCE"), IncidentSeverity.HIGH, "SECRET_RECOMMENDATION",
                IncidentFamily.SECURITY, TicketProposalStatus.PROPOSED, TIME));
    }

    @Test
    void filtersBeforePaginationAndCountsWithStableOrdering() throws Exception {
        var first = get("/api/logs?page=0&size=1", null, "synthetic-test-key");
        assertEquals(200, first.statusCode());
        var body = json.readTree(first.body());
        assertEquals(2, body.path("totalElements").asInt());
        assertEquals(FIRST.toString(), body.path("items").get(0).path("id").asString());
        assertEquals(0, body.path("page").asInt());
        assertEquals(1, body.path("size").asInt());
        assertEquals(3, body.path("items").get(0).size());
        assertFalse(first.body().contains("SECRET_"));
        var second = json.readTree(get("/api/logs?page=1&size=1", null, "synthetic-test-key").body());
        assertEquals(2, second.path("totalElements").asInt());
        assertEquals(SECOND.toString(), second.path("items").get(0).path("id").asString());
        var empty = json.readTree(get("/api/logs?page=3&size=1", null, "synthetic-test-key").body());
        assertEquals(2, empty.path("totalElements").asInt());
        assertEquals(0, empty.path("items").size());
        var wildcard = json.readTree(get("/api/logs", jwt(List.of("*"), List.of("api")), null).body());
        assertEquals(3, wildcard.path("totalElements").asInt());
        assertEquals(FORBIDDEN.toString(), wildcard.path("items").get(0).path("id").asString());
        var otherService = json.readTree(get("/api/logs", jwt(List.of("dev"), List.of("*")), null).body());
        assertEquals(3, otherService.path("totalElements").asInt());
    }

    @Test
    void returnsOnlyDocumentedSafeFieldsForAllowedDetail() throws Exception {
        var response = get("/api/logs/" + FIRST, jwt(List.of("dev"), List.of("api")), null);
        assertEquals(200, response.statusCode());
        var body = json.readTree(response.body());
        assertEquals(FIRST.toString(), body.path("event").path("id").asString());
        assertEquals("ERROR", body.path("event").path("level").asString());
        assertEquals("SECURITY", body.path("analysis").path("family").asString());
        assertEquals(PROPOSAL.toString(), body.path("proposal").path("id").asString());
        assertEquals("PROPOSED", body.path("proposal").path("status").asString());
        assertEquals(3, body.path("event").size());
        assertEquals(3, body.path("analysis").size());
        assertEquals(5, body.path("proposal").size());
        assertFalse(response.body().contains("SECRET_"));
        var withoutAssociated = json.readTree(get("/api/logs/" + SECOND, null, "synthetic-test-key").body());
        assertTrue(withoutAssociated.path("analysis").isNull());
        assertTrue(withoutAssociated.path("proposal").isNull());
    }

    @Test
    void rejectsForbiddenUnknownInvalidAndUnauthenticatedRequests() throws Exception {
        assertEquals(404, get("/api/logs/" + FORBIDDEN, null, "synthetic-test-key").statusCode());
        assertEquals(404, get("/api/logs/" + UUID.randomUUID(), null, "synthetic-test-key").statusCode());
        for (String path : List.of("/api/logs/not-a-uuid", "/api/logs/1-1-1-1-1",
                "/api/logs?page=-1", "/api/logs?size=0", "/api/logs?size=101",
                "/api/logs?page=abc", "/api/logs?page=", "/api/logs?size=",
                "/api/logs?page=2147483647&size=2")) {
            assertEquals(400, get(path, null, "synthetic-test-key").statusCode(), path);
        }
        assertEquals(401, get("/api/logs", null, null).statusCode());
        assertEquals(401, get("/api/logs", null, "wrong-key").statusCode());
        assertEquals(401, get("/api/logs", jwt(List.of("dev"), List.of("api")),
                "synthetic-test-key").statusCode());
        assertEquals(404, get("/api/logs/" + FIRST, jwt(List.of("prod"), List.of("api")), null).statusCode());
        assertEquals(404, get("/api/logs/" + FIRST, jwt(List.of("dev"), List.of("other")), null).statusCode());
    }

    @Test
    void enforcesRolesAndRequiresBothScopeDimensionsOnTheRealApi() throws Exception {
        for (String role : List.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN")) {
            assertEquals(200, get("/api/logs", jwt(role, List.of("dev"), List.of("api")), null).statusCode());
        }
        assertEquals(403, get("/api/logs", jwt("UNKNOWN", List.of("dev"), List.of("api")), null).statusCode());
        assertEquals(403, get("/api/logs", jwt("MINDOPS_VIEWER", List.of(), List.of("api")), null).statusCode());
        assertEquals(403, get("/api/logs", jwt("MINDOPS_VIEWER", List.of("dev"), List.of()), null).statusCode());
    }

    @Test
    void intersectsMultipleValuesAndReturnsAnEmptyPageWhenNothingIsAllowed() throws Exception {
        var allowed = get("/api/logs?size=2", jwt(List.of("dev", "prod"), List.of("api")), null);
        assertEquals(200, allowed.statusCode());
        var body = json.readTree(allowed.body());
        assertEquals(3, body.path("totalElements").asInt());
        assertEquals(2, body.path("items").size());
        assertEquals(FORBIDDEN.toString(), body.path("items").get(0).path("id").asString());
        assertEquals(FIRST.toString(), body.path("items").get(1).path("id").asString());
        var next = get("/api/logs?page=1&size=2", jwt(List.of("dev", "prod"), List.of("api")), null);
        assertEquals(200, next.statusCode());
        assertEquals(SECOND.toString(), json.readTree(next.body()).path("items").get(0).path("id").asString());
        var none = get("/api/logs", jwt(List.of("missing"), List.of("*")), null);
        assertEquals(200, none.statusCode());
        assertEquals(0, json.readTree(none.body()).path("totalElements").asInt());
        assertEquals(0, json.readTree(none.body()).path("items").size());
    }

    @Test
    void handlesPaginationBoundariesAndIndependentAssociatedRecords() throws Exception {
        var minimum = get("/api/logs?size=1", null, "synthetic-test-key");
        var maximum = get("/api/logs?size=100", null, "synthetic-test-key");
        assertEquals(200, minimum.statusCode());
        assertEquals(200, maximum.statusCode());
        assertEquals(100, json.readTree(maximum.body()).path("size").asInt());
        assertEquals(2, json.readTree(maximum.body()).path("items").size());

        proposals.deleteAll();
        var analysisOnly = get("/api/logs/" + FIRST, null, "synthetic-test-key");
        assertEquals(200, analysisOnly.statusCode());
        assertEquals("SECURITY", json.readTree(analysisOnly.body()).path("analysis").path("family").asString());
        assertTrue(json.readTree(analysisOnly.body()).path("proposal").isNull());

        analyses.deleteAll();
        proposals.save(new IncidentTicketProposalEntity(PROPOSAL, FIRST, "SECRET_SUMMARY",
                List.of("SECRET_EVIDENCE"), IncidentSeverity.HIGH, "SECRET_RECOMMENDATION",
                IncidentFamily.SECURITY, TicketProposalStatus.PROPOSED, TIME));
        var proposalOnly = get("/api/logs/" + FIRST, null, "synthetic-test-key");
        assertEquals(200, proposalOnly.statusCode());
        assertTrue(json.readTree(proposalOnly.body()).path("analysis").isNull());
        assertEquals(PROPOSAL.toString(), json.readTree(proposalOnly.body()).path("proposal").path("id").asString());
        assertFalse(proposalOnly.body().contains("SECRET_"));
    }

    private LogEventEntity event(UUID id, String environment, String service, Instant time) {
        return new LogEventEntity(id, "SECRET_SOURCE", environment, time, LogLevel.ERROR, service,
                "SECRET_CORRELATION", "SECRET_MESSAGE", "SECRET_STACK", Map.of("secret", "SECRET_METADATA"));
    }

    private HttpResponse<String> get(String path, String token, String key) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (key != null) builder.header("X-Internal-Api-Key", key);
        return HttpClient.newHttpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String jwt(List<String> environments, List<String> services) throws Exception {
        return jwt("MINDOPS_VIEWER", environments, services);
    }

    private String jwt(String role, List<String> environments, List<String> services) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer("https://issuer.example.test").audience("test")
                .subject("test").expirationTime(Date.from(Instant.now().plusSeconds(120)))
                .claim("roles", List.of(role)).claim("environments", environments)
                .claim("services", services).build();
        var token = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        token.sign(new RSASSASigner((RSAPrivateKey) KEYS.getPrivate()));
        return token.serialize();
    }

    private static KeyPair keys() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtBeans {
        @Bean
        @Primary
        JwtDecoder testDecoder() {
            var decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
            decoder.setJwtValidator(LogReadJwtValidation.forIssuerAndAudience("https://issuer.example.test", "test"));
            return decoder;
        }
    }
}
