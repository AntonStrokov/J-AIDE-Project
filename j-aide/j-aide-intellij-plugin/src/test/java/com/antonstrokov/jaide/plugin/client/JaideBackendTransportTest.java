package com.antonstrokov.jaide.plugin.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

import static com.antonstrokov.jaide.plugin.util.TestConstants.TRACE_ID;
import static java.net.HttpURLConnection.HTTP_BAD_REQUEST;
import static java.net.HttpURLConnection.HTTP_OK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JaideBackendTransportTest {

    private static final String LOOPBACK_HOST = "127.0.0.1";
    private static final String URL_TEMPLATE = "http://%s:%s%s";
    private static final String SLOW_BODY_PATH = "/slow-body";
    private static final String ERROR_PATH = "/error";
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String AI_REQUEST_URL = "http://127.0.0.1:8080/ai/explain";
    private static final String SETUP_CHECK_URL = "http://127.0.0.1:8080/ai/health?diagnostics=true";
    private static final String EMPTY_JSON = "{}";

    private static final int AUTO_ASSIGNED_PORT = 0;
    private static final int DEFAULT_BACKLOG = 0;
    private static final int IMMEDIATE_STOP_DELAY_SECONDS = 0;
    private static final long NO_RESPONSE_BODY = -1L;
    private static final long RESPONSE_BODY_LENGTH = 2L;
    private static final long STALL_DELAY_MILLIS = 3500L;
    private static final long BODY_TIMEOUT_SECONDS = 2L;
    private static final long TEST_TIMEOUT_SECONDS = 10L;
    private static final long AI_REQUEST_TIMEOUT_SECONDS = 75L;
    private static final long SETUP_CHECK_TIMEOUT_SECONDS = 210L;

    @Test
    @Timeout(TEST_TIMEOUT_SECONDS)
    void shouldTimeOutWhenResponseBodyStalls() throws Exception {
        final HttpServer server = HttpServer.create(
                new InetSocketAddress(LOOPBACK_HOST, AUTO_ASSIGNED_PORT), DEFAULT_BACKLOG
        );
        server.createContext(SLOW_BODY_PATH, exchange -> {
            try {
                exchange.sendResponseHeaders(HTTP_OK, RESPONSE_BODY_LENGTH);
                final var body = exchange.getResponseBody();
                body.write('O');
                body.flush();
                Thread.sleep(STALL_DELAY_MILLIS);
                body.write('K');
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(URL_TEMPLATE.formatted(
                            LOOPBACK_HOST, server.getAddress().getPort(), SLOW_BODY_PATH)))
                    .timeout(Duration.ofSeconds(BODY_TIMEOUT_SECONDS))
                    .GET()
                    .build();

            final JaideBackendTransport transport = new JaideBackendTransport();
            assertThrows(HttpTimeoutException.class, () -> transport.send(request));
        } finally {
            server.stop(IMMEDIATE_STOP_DELAY_SECONDS);
        }
    }

    @Test
    void shouldSetDifferentTimeoutsForAiRequestAndSetupCheck() {
        final JaideBackendTransport transport = new JaideBackendTransport();

        final var aiRequest = transport.buildJsonPostRequest(AI_REQUEST_URL, EMPTY_JSON);
        final var setupCheck = transport.buildGetRequest(SETUP_CHECK_URL);

        assertEquals(Duration.ofSeconds(AI_REQUEST_TIMEOUT_SECONDS), aiRequest.timeout().orElseThrow());
        assertEquals(Duration.ofSeconds(SETUP_CHECK_TIMEOUT_SECONDS), setupCheck.timeout().orElseThrow());
    }

    @Test
    @Timeout(TEST_TIMEOUT_SECONDS)
    void shouldPreserveTraceIdFromBackendErrorResponse() throws Exception {
        final HttpServer server = HttpServer.create(
                new InetSocketAddress(LOOPBACK_HOST, AUTO_ASSIGNED_PORT), DEFAULT_BACKLOG
        );
        server.createContext(ERROR_PATH, exchange -> {
            try {
                exchange.getResponseHeaders().set(TRACE_ID_HEADER, TRACE_ID);
                exchange.sendResponseHeaders(HTTP_BAD_REQUEST, NO_RESPONSE_BODY);
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final JaideBackendTransport transport = new JaideBackendTransport();
            final var request = transport.buildGetRequest(
                    URL_TEMPLATE.formatted(LOOPBACK_HOST, server.getAddress().getPort(), ERROR_PATH)
            );

            final var exception = assertThrows(JaideBackendException.class, () -> transport.send(request));
            assertEquals(HTTP_BAD_REQUEST, exception.statusCode());
            assertEquals(TRACE_ID, exception.traceId());
        } finally {
            server.stop(IMMEDIATE_STOP_DELAY_SECONDS);
        }
    }
}
