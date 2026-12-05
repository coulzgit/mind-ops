package com.logops.coreservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "MINDOPS_API_DOCS_ENABLED=true")
@ActiveProfiles("test")
class OpenApiOptInTest {
    @LocalServerPort
    private int port;

    @Test
    void enablesDocumentationOutsideDevWhenExplicitlyRequested() throws Exception {
        for (String path : new String[] {"/v3/api-docs", "/swagger-ui/index.html"}) {
            var request = HttpRequest.newBuilder(
                    URI.create("http://localhost:" + port + path)).GET().build();
            var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), path);
        }
    }
}
