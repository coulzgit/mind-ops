package com.logops.coreservice.infrastructure.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogReadJwksTransportTest {
    @Test
    void acceptsTrustedHttpsJwksAndDoesNotFollowDowngrade(@TempDir Path temp) throws Exception {
        var tls = testTls(temp);
        var previous = SSLContext.getDefault();
        SSLContext.setDefault(tls);
        var pair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        var publicKey = new RSAKey.Builder((RSAPublicKey) pair.getPublic()).keyID("test").build();
        var hits = new AtomicInteger();
        var http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        http.createContext("/jwks", exchange -> {
            hits.incrementAndGet();
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });
        var https = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        https.setHttpsConfigurator(new HttpsConfigurator(tls));
        https.createContext("/jwks", exchange -> {
            byte[] body = ("{\"keys\":[" + publicKey.toJSONString() + "]}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        https.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().set("Location", "http://127.0.0.1:" + http.getAddress().getPort() + "/jwks");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        http.start();
        https.start();
        try {
            var claims = new JWTClaimsSet.Builder().issuer("https://issuer.example.test").audience("test")
                    .subject("user").expirationTime(Date.from(Instant.now().plusSeconds(120))).build();
            var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(), claims);
            token.sign(new RSASSASigner((RSAPrivateKey) pair.getPrivate()));
            String base = "https://localhost:" + https.getAddress().getPort();
            var config = new LogReadJwtConfiguration();
            assertEquals("user", config.logReadJwtDecoder("https://issuer.example.test", "test", base + "/jwks")
                    .decode(token.serialize()).getSubject());
            assertThrows(JwtException.class, () -> config
                    .logReadJwtDecoder("https://issuer.example.test", "test", base + "/redirect")
                    .decode(token.serialize()));
            assertEquals(0, hits.get());
        } finally {
            https.stop(0);
            http.stop(0);
            SSLContext.setDefault(previous);
        }
    }

    private SSLContext testTls(Path temp) throws Exception {
        Path storePath = temp.resolve("server.p12");
        String executable = Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
        var process = new ProcessBuilder(executable, "-genkeypair", "-alias", "server", "-keyalg", "RSA",
                "-keystore", storePath.toString(), "-storetype", "PKCS12", "-storepass", "test-password",
                "-keypass", "test-password", "-dname", "CN=localhost", "-ext", "SAN=dns:localhost",
                "-validity", "1", "-noprompt").redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
        var store = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(storePath)) {
            store.load(input, "test-password".toCharArray());
        }
        var keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keys.init(store, "test-password".toCharArray());
        var trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(store);
        var context = SSLContext.getInstance("TLS");
        context.init(keys.getKeyManagers(), trust.getTrustManagers(), null);
        return context;
    }
}
