package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.enums.IncidentSeverity;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class JiraCloudHttpGateway implements JiraGateway {
    private static final int MAX_RESPONSE = 65536;
    private final JiraCloudSettings settings;
    private final JiraCredentials credentials;
    private final HttpClient client;
    private final URI endpoint;
    private final JsonMapper json = JsonMapper.builder().build();

    JiraCloudHttpGateway(JiraCloudSettings settings, JiraCredentials credentials) {
        this(settings, credentials, settings.instance(), HttpClient.newBuilder()
                .connectTimeout(settings.timeout()).followRedirects(HttpClient.Redirect.NEVER).build());
    }

    JiraCloudHttpGateway(JiraCloudSettings settings, JiraCredentials credentials, URI endpoint, HttpClient client) {
        this.settings = settings;
        this.credentials = credentials;
        this.endpoint = endpoint;
        this.client = client;
    }

    @Override
    public String create(String marker, IncidentSeverity severity) {
        validateMarker(marker);
        String payload = new JiraCloudPayload(json, settings).create(marker, severity);
        var request = request("/rest/api/3/issue").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
        return key(send(request, 201).path("key"));
    }

    @Override
    public Optional<String> findByMarker(String marker) {
        validateMarker(marker);
        String jql = "project = \"" + settings.project() + "\" AND labels = \"" + marker + "\"";
        String query = URLEncoder.encode(jql, StandardCharsets.UTF_8);
        var request = request("/rest/api/3/search/jql?jql=" + query + "&maxResults=2&fields=key").GET().build();
        var result = send(request, 200);
        var issues = result.path("issues");
        if (!result.path("isLast").isBoolean() || !result.path("isLast").asBoolean()
                || !issues.isArray() || issues.size() > 1) {
            throw new TicketPublicationException("Jira reconciliation is inconclusive");
        }
        return issues.isEmpty() ? Optional.empty() : Optional.of(key(issues.get(0).path("key")));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(endpoint.resolve(path)).timeout(settings.timeout())
                .header("Accept", "application/json").header("Authorization", credentials.authorization());
    }

    private JsonNode send(HttpRequest request, int expectedStatus) {
        var call = client.sendAsync(request, ignored -> new BoundedBodySubscriber(MAX_RESPONSE));
        try {
            var response = call.get(settings.timeout().toMillis(), TimeUnit.MILLISECONDS);
            if (response.statusCode() != expectedStatus) {
                throw new TicketPublicationException("Jira request failed with HTTP " + response.statusCode());
            }
            var result = json.readTree(response.body());
            if (result == null || !result.isObject()) {
                throw new TicketPublicationException("Jira returned invalid JSON");
            }
            return result;
        } catch (InterruptedException exception) {
            call.cancel(true);
            Thread.currentThread().interrupt();
            throw new TicketPublicationException("Jira request interrupted; outcome may be uncertain");
        } catch (TimeoutException exception) {
            call.cancel(true);
            throw new TicketPublicationException("Jira request timed out; outcome may be uncertain");
        } catch (ExecutionException | JacksonException exception) {
            throw new TicketPublicationException("Jira request failed or returned invalid JSON; outcome may be uncertain");
        }
    }

    private String key(JsonNode node) {
        if (!node.isTextual() || !node.asString().matches(
                java.util.regex.Pattern.quote(settings.project()) + "-[0-9]{1,20}")) {
            throw new TicketPublicationException("Jira returned an invalid issue reference");
        }
        return node.asString();
    }

    private static void validateMarker(String marker) {
        if (marker == null || !marker.matches("mindops-[0-9a-f]{32}")) {
            throw new TicketPublicationException("Invalid Jira reconciliation marker");
        }
    }
}
