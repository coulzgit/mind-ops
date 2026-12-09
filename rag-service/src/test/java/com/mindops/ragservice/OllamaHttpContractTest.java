package com.mindops.ragservice;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class OllamaHttpContractTest {
    @Test
    void embeddingClientUsesLocalOllamaHttpContract() throws Exception {
        var requests = new AtomicInteger();
        var method = new AtomicReference<String>();
        var requestBody = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/embed", exchange -> {
            requests.incrementAndGet();
            method.set(exchange.getRequestMethod());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"model\":\"synthetic\",\"embeddings\":[[0.1,0.2,0.3]]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        try {
            var model = OllamaLocalIntegrationTest.model(
                    "http://127.0.0.1:" + server.getAddress().getPort(), "synthetic");
            assertThat(model.embed("synthetic runbook")).containsExactly(0.1f, 0.2f, 0.3f);
            assertThat(requests).hasValue(1);
            assertThat(method).hasValue("POST");
            assertThat(requestBody.get()).contains("\"model\":\"synthetic\"", "synthetic runbook");
        } finally {
            server.stop(0);
        }
    }
}
