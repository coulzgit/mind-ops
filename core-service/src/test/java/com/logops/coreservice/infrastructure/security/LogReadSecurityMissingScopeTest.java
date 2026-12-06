package com.logops.coreservice.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "MINDOPS_INTERNAL_API_KEY=synthetic-test-key",
        "MINDOPS_INTERNAL_ENVIRONMENTS=dev",
        "MINDOPS_INTERNAL_SERVICES="
})
@ActiveProfiles("test")
class LogReadSecurityMissingScopeTest {
    @LocalServerPort
    private int port;

    @Test
    void configuredKeyWithoutBothScopeDimensionsIsForbidden() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/logs"))
                .header("X-Internal-Api-Key", "synthetic-test-key").GET().build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(403, response.statusCode());
    }
}
