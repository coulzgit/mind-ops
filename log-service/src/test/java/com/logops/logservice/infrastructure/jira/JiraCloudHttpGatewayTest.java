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
        var fields = JsonMapper.builder().build().readTree(requestBody.get()).path("fields");
        assertEquals("TEST", fields.path("project").path("key").asString());
        assertEquals("10000", fields.path("issuetype").path("id").asString());
        assertEquals("10001", fields.path("priority").path("id").asString());
        assertEquals("Mind Ops incident - HIGH", fields.path("summary").asString());
        assertEquals(MARKER, fields.path("labels").get(0).asString());
        assertEquals("approved-static-value", fields.path("customfield_123").asString());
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
