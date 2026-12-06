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
        "MINDOPS_INTERNAL_API_KEY=", "MINDOPS_INTERNAL_ENVIRONMENTS=", "MINDOPS_INTERNAL_SERVICES=",
        "MINDOPS_JWT_ISSUER=", "MINDOPS_JWT_AUDIENCE=", "MINDOPS_JWT_JWK_SET_URI="
})
@ActiveProfiles("test")
class LogReadSecurityUnconfiguredTest {
    @LocalServerPort
    private int port;

    @Test
    void missingCredentialsAndConfigurationDoNotGrantAccess() throws Exception {
        assertEquals(401, get("X-Internal-Api-Key", "test"));
        assertEquals(401, get("Authorization", "Bearer invalid"));
    }

    private int get(String header, String value) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/logs"))
                .header(header, value).GET().build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
