package com.antonstrokov.j_aide.core.integration.ollama;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OllamaClientTest {

    @Test
    void shouldTimeOutWhenGenerationResponseIsSlow() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/generate", exchange -> {
            try {
                exchange.getRequestBody().readAllBytes();
                Thread.sleep(2500);
                final byte[] json = "{\"response\":\"OK\",\"done\":true}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, json.length);
                exchange.getResponseBody().write(json);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            final AiProperties properties = new AiProperties(
                    new AiProperties.Ollama(baseUrl, "test-model", 0.1, 1),
                    new AiProperties.Limits(2000, 15000, 2000)
            );
            final OllamaClient client = new OllamaClient(properties);

            final RestClientException failure = assertThrows(
                    RestClientException.class, () -> client.generate("Reply with OK only.")
            );
            assertInstanceOf(SocketTimeoutException.class, failure.getMostSpecificCause());
            assertInstanceOf(SocketTimeoutException.class, failure.getMostSpecificCause());
        } finally {
            server.stop(0);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {404, 500})
    void shouldPreserveHttpStatusWhenVersionRequestFails(int status) throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/version", exchange -> {
            try {
                exchange.sendResponseHeaders(status, -1);
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            final AiProperties properties = new AiProperties(
                    new AiProperties.Ollama(baseUrl, "test-model", 0.1, 5),
                    new AiProperties.Limits(2000, 15000, 2000)
            );
            final OllamaClient client = new OllamaClient(properties);

            final RestClientResponseException failure = assertThrows(
                    RestClientResponseException.class, client::getVersion
            );
            assertEquals(status, failure.getStatusCode().value());
        } finally {
            server.stop(0);
        }
    }
}
