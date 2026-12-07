package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class JiraCloudHttpGatewayTest {
    private static final String MARKER = "mindops-0123456789abcdef0123456789abcdef";
    private HttpServer server;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> query = new AtomicReference<>();
    private final AtomicReference<String> method = new AtomicReference<>();
    private final AtomicReference<String> path = new AtomicReference<>();
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private volatile int status = 201;
    private volatile String response = "{\"key\":\"TEST-12\"}";
    private volatile boolean delay;
    private volatile boolean delayBody;
    private JiraCloudHttpGateway gateway;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rest/api/3/", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            query.set(exchange.getRequestURI().getRawQuery());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            if (delay) {
                try {
                    Thread.sleep(800);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            if (delayBody) {
                try {
                    Thread.sleep(800);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        var settings = new JiraCloudSettings(URI.create("https://synthetic.atlassian.net"),
                "TEST", "10000", "10001", "10002", Duration.ofMillis(300), true, true, true,
                Map.of("customfield_123", "approved-static-value"));
        gateway = new JiraCloudHttpGateway(settings, new JiraCredentials("test@example.invalid", "synthetic-token"),
                URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void mapsFixedSafeFieldsAndAuthenticates() {
        assertEquals("TEST-12", gateway.create(MARKER, IncidentSeverity.HIGH));
        assertEquals("POST", method.get());
        assertEquals("/rest/api/3/issue", path.get());
        assertEquals("application/json", contentType.get());
        var fields = JsonMapper.builder().build().readTree(requestBody.get()).path("fields");
        assertEquals("TEST", fields.path("project").path("key").asString());
        assertEquals("10000", fields.path("issuetype").path("id").asString());
        assertEquals("10001", fields.path("priority").path("id").asString());
        assertEquals("Mind Ops incident - HIGH", fields.path("summary").asString());
        assertEquals(MARKER, fields.path("labels").get(0).asString());
        assertEquals("approved-static-value", fields.path("customfield_123").asString());
        var description = fields.path("description");
        assertEquals("doc", description.path("type").asString());
        assertEquals(1, description.path("version").asInt());
        assertEquals("Investigate the incident using authorized internal tools.",
                description.path("content").get(0).path("content").get(0).path("text").asString());
        assertEquals(7, fields.size());
        assertFalse(requestBody.get().contains("SECRET"));
        String basic = java.util.Base64.getEncoder().encodeToString(
                "test@example.invalid:synthetic-token".getBytes(StandardCharsets.UTF_8));
        assertEquals("Basic " + basic, authorization.get());
    }

    @Test
    void searchRequiresOneConclusiveResult() {
        status = 200;
        response = "{\"isLast\":true,\"issues\":[{\"key\":\"TEST-12\"}]}";
        assertEquals("TEST-12", gateway.findByMarker(MARKER).orElseThrow());
        assertEquals("GET", method.get());
        assertEquals("/rest/api/3/search/jql", path.get());
        assertTrue(java.net.URLDecoder.decode(query.get(), StandardCharsets.UTF_8)
                .contains("labels = \"" + MARKER + "\""));
        response = "{\"isLast\":true,\"issues\":[]}";
        assertTrue(gateway.findByMarker(MARKER).isEmpty());
        response = "{\"isLast\":false,\"issues\":[{\"key\":\"TEST-12\"}]}";
        assertThrows(TicketPublicationException.class, () -> gateway.findByMarker(MARKER));
        response = "{\"isLast\":true,\"issues\":[{\"key\":\"TEST-12\"},{\"key\":\"TEST-13\"}]}";
        assertThrows(TicketPublicationException.class, () -> gateway.findByMarker(MARKER));
        assertThrows(TicketPublicationException.class, () -> gateway.findByMarker("x OR project = OTHER"));
    }

    @Test
    void rejectsErrorsInvalidBodiesAndTimeoutWithoutLeakingCredentials() {
        status = 403;
        response = "synthetic-token";
        var failure = assertThrows(TicketPublicationException.class,
                () -> gateway.create(MARKER, IncidentSeverity.HIGH));
        assertFalse(failure.toString().contains("synthetic-token"));
        status = 201;
        response = "{\"key\":\"OTHER-12\"}";
        assertThrows(TicketPublicationException.class, () -> gateway.create(MARKER, IncidentSeverity.HIGH));
        response = "{invalid";
        assertThrows(TicketPublicationException.class, () -> gateway.create(MARKER, IncidentSeverity.HIGH));
        response = "{\"key\":\"TEST-12\"}";
        delay = true;
        assertThrows(TicketPublicationException.class, () -> gateway.create(MARKER, IncidentSeverity.HIGH));
    }

    @Test
    void rejectsOversizedResponses() {
        response = "x".repeat(65537);
        assertThrows(TicketPublicationException.class, () -> gateway.create(MARKER, IncidentSeverity.HIGH));
    }

    @Test
    void acceptsResponseExactlyAtSizeLimit() {
        var prefix = "{\"key\":\"TEST-12\",\"padding\":\"";
        var suffix = "\"}";
        response = prefix + "x".repeat(65536 - prefix.length() - suffix.length()) + suffix;
        assertEquals(65536, response.getBytes(StandardCharsets.UTF_8).length);
        assertEquals("TEST-12", gateway.create(MARKER, IncidentSeverity.HIGH));
    }

    @Test
    void rejectsUnauthorizedAndUnexpectedSuccessStatuses() {
        for (int code : new int[] {401, 403, 429, 500, 200}) {
            status = code;
            response = "synthetic-token";
            var failure = assertThrows(TicketPublicationException.class,
                    () -> gateway.create(MARKER, IncidentSeverity.HIGH));
            assertFalse(failure.toString().contains("synthetic-token"));
        }
    }

    @Test
    void timesOutWhenResponseBodyStallsAfterHeaders() {
        delayBody = true;
        assertThrows(TicketPublicationException.class, () -> gateway.create(MARKER, IncidentSeverity.HIGH));
    }

    @Test
    void mapsCriticalPriority() {
        assertEquals("TEST-12", gateway.create(MARKER, IncidentSeverity.CRITICAL));
        var fields = JsonMapper.builder().build().readTree(requestBody.get()).path("fields");
        assertEquals("10002", fields.path("priority").path("id").asString());
    }
}
