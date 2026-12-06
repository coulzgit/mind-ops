package com.logops.coreservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class OpenApiEnabledTest {
    @LocalServerPort
    private int port;

    @Autowired
    private JsonMapper mapper;

    @Test
    void servesOpenApiContractForLogCollection() throws Exception {
        var response = get("/v3/api-docs");
        assertEquals(200, response.statusCode());
        var document = mapper.readTree(response.body());
        var operation = document.path("paths").path("/api/logs/collect").path("post");
        assertTrue(operation.isObject());
        assertTrue(operation.path("responses").has("202"));
        assertTrue(operation.path("responses").has("400"));
        assertTrue(operation.path("responses").has("503"));
        assertFalse(operation.path("responses").has("200"));
        assertTrue(operation.path("requestBody").path("content").has("application/json"));
        var schema = document.path("components").path("schemas").path("RawLogRecord");
        assertTrue(schema.path("properties").has("occurredAt"));
        assertTrue(schema.path("required").toString().contains("\"message\""));
    }

    @Test
    void documentsReadOperationsAndBothAuthenticationMethods() throws Exception {
        var document = mapper.readTree(get("/v3/api-docs").body());
        var list = document.path("paths").path("/api/logs").path("get");
        var detail = document.path("paths").path("/api/logs/{id}").path("get");
        assertTrue(list.isObject());
        assertTrue(detail.path("responses").has("404"));
        assertEquals(2, list.path("security").size());
        var schemes = document.path("components").path("securitySchemes");
        assertEquals("bearer", schemes.path("bearerAuth").path("scheme").asString());
        assertEquals("X-Internal-Api-Key", schemes.path("internalApiKey").path("name").asString());
    }

    @Test
    void documentedCollectionEndpointAcceptsValidAndRejectsInvalidInput() throws Exception {
        var accepted = post("""
                {"source":"server","environment":"test","occurredAt":"2026-12-04T12:00:00Z",
                 "level":"info","service":"api","message":"started"}
                """);
        assertEquals(202, accepted.statusCode());
        assertTrue(mapper.readTree(accepted.body()).path("eventId").isTextual());
        assertEquals(400, post("{}").statusCode());
    }

    @Test
    void servesSwaggerUiAndItsConfiguration() throws Exception {
        var page = get("/swagger-ui/index.html");
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("Swagger UI"));
        assertEquals(200, get("/swagger-ui/swagger-initializer.js").statusCode());
        var configuration = get("/v3/api-docs/swagger-config");
        assertEquals(200, configuration.statusCode());
        var config = mapper.readTree(configuration.body());
        assertEquals("/v3/api-docs", config.path("url").asString());
        assertTrue(config.path("validatorUrl").isMissingNode()
                || config.path("validatorUrl").isNull()
                || config.path("validatorUrl").asString().isBlank(), configuration.body());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String body) throws Exception {
        return HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/logs/collect"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
