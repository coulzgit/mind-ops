package com.logops.coreservice.infrastructure.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogReadJwtConfigurationTest {
    @Test
    void configuredDecoderUsesJwksAndValidatesTokens() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        var publicKey = new RSAKey.Builder((RSAPublicKey) pair.getPublic()).keyID("test").build();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/jwks", exchange -> {
            byte[] body = ("{\"keys\":[" + publicKey.toJSONString() + "]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        try {
            String issuer = "https://issuer.example.test";
            var decoder = new LogReadJwtConfiguration().logReadJwtDecoder(issuer, "audience-test",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/jwks");
            var claims = new JWTClaimsSet.Builder().issuer(issuer).audience("audience-test")
                    .subject("test-user").expirationTime(Date.from(Instant.now().plusSeconds(120))).build();
            var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(), claims);
            token.sign(new RSASSASigner((RSAPrivateKey) pair.getPrivate()));
            assertEquals("test-user", decoder.decode(token.serialize()).getSubject());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void unconfiguredDecoderFailsClosed() {
        var decoder = new LogReadJwtConfiguration().logReadJwtDecoder("", "", "");
        assertThrows(JwtException.class, () -> decoder.decode("invalid"));
    }
}
