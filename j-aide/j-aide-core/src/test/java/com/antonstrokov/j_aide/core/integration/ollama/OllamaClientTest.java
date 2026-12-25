package com.antonstrokov.j_aide.core.integration.ollama;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

import static com.antonstrokov.j_aide.core.util.TestConstants.LOOPBACK_HOST;
import static com.antonstrokov.j_aide.core.util.TestSupport.createOllamaProperties;
import static java.net.HttpURLConnection.HTTP_INTERNAL_ERROR;
import static java.net.HttpURLConnection.HTTP_NOT_FOUND;
import static java.net.HttpURLConnection.HTTP_OK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OllamaClientTest {

    private static final String TEST_MODEL = "test-model";
    private static final long SLOW_RESPONSE_DELAY_MILLIS = 2500L;
    private static final long GENERATION_TIMEOUT_SECONDS = 1L;
    private static final long VERSION_TIMEOUT_SECONDS = 5L;

    private static final int AUTO_ASSIGNED_PORT = 0;
    private static final int DEFAULT_BACKLOG = 0;
    private static final int IMMEDIATE_STOP_DELAY_SECONDS = 0;
    private static final long NO_RESPONSE_BODY = -1L;

    private static final String VERSION_PATH = "/api/version";
    private static final String GENERATE_PATH = "/api/generate";
    private static final String GENERATE_PROMPT = "Reply with OK only.";
    private static final String GENERATION_RESPONSE_JSON = "{\"response\":\"OK\",\"done\":true}";

    @Test
    void shouldTimeOutWhenGenerationResponseIsSlow() throws IOException {
        final HttpServer server = HttpServer.create(
                new InetSocketAddress(LOOPBACK_HOST, AUTO_ASSIGNED_PORT), DEFAULT_BACKLOG
        );
        server.createContext(GENERATE_PATH, exchange -> {
            try {
                exchange.getRequestBody().readAllBytes();
                Thread.sleep(SLOW_RESPONSE_DELAY_MILLIS);
                final byte[] json = GENERATION_RESPONSE_JSON
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
                exchange.sendResponseHeaders(HTTP_OK, json.length);
                exchange.getResponseBody().write(json);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final AiProperties properties = createOllamaProperties(
                    server.getAddress().getPort(), TEST_MODEL, GENERATION_TIMEOUT_SECONDS);
            final OllamaClient client = new OllamaClient(properties);

            final RestClientException failure = assertThrows(
                    RestClientException.class, () -> client.generate(GENERATE_PROMPT)
            );
            assertInstanceOf(SocketTimeoutException.class, failure.getMostSpecificCause());
        } finally {
            server.stop(IMMEDIATE_STOP_DELAY_SECONDS);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {HTTP_NOT_FOUND, HTTP_INTERNAL_ERROR})
    void shouldPreserveHttpStatusWhenVersionRequestFails(int status) throws IOException {
        final HttpServer server = HttpServer.create(
                new InetSocketAddress(LOOPBACK_HOST, AUTO_ASSIGNED_PORT), DEFAULT_BACKLOG
        );
        server.createContext(VERSION_PATH, exchange -> {
            try {
                exchange.sendResponseHeaders(status, NO_RESPONSE_BODY);
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final AiProperties properties = createOllamaProperties(
                    server.getAddress().getPort(), TEST_MODEL, VERSION_TIMEOUT_SECONDS);
            final OllamaClient client = new OllamaClient(properties);

            final RestClientResponseException failure = assertThrows(
                    RestClientResponseException.class, client::getVersion
            );
            assertEquals(status, failure.getStatusCode().value());
        } finally {
            server.stop(IMMEDIATE_STOP_DELAY_SECONDS);
        }
    }
}
