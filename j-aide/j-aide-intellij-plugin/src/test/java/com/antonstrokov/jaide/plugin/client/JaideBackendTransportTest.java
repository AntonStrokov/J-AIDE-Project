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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JaideBackendTransportTest {

    @Test
    @Timeout(10)
    void shouldTimeOutWhenResponseBodyStalls() throws Exception {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/slow-body", exchange -> {
            try {
                exchange.sendResponseHeaders(200, 2);
                final var body = exchange.getResponseBody();
                body.write('O');
                body.flush();
                Thread.sleep(3500);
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
                    .uri(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/slow-body"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();

            final JaideBackendTransport transport = new JaideBackendTransport();
            assertThrows(HttpTimeoutException.class, () -> transport.send(request));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void shouldSetDifferentTimeoutsForAiRequestAndSetupCheck() {
        final JaideBackendTransport transport = new JaideBackendTransport();

        final var aiRequest = transport.buildJsonPostRequest("http://127.0.0.1:8080/ai/explain", "{}");
        final var setupCheck = transport.buildGetRequest("http://127.0.0.1:8080/ai/health?diagnostics=true");

        assertEquals(Duration.ofSeconds(75), aiRequest.timeout().orElseThrow());
        assertEquals(Duration.ofSeconds(210), setupCheck.timeout().orElseThrow());
    }

    @Test
    @Timeout(10)
    void shouldPreserveTraceIdFromBackendErrorResponse() throws Exception {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/error", exchange -> {
            try {
                exchange.getResponseHeaders().set("X-Trace-Id", TRACE_ID);
                exchange.sendResponseHeaders(400, -1);
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            final JaideBackendTransport transport = new JaideBackendTransport();
            final var request = transport.buildGetRequest(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/error"
            );

            final var exception = assertThrows(JaideBackendException.class, () -> transport.send(request));
            assertEquals(400, exception.statusCode());
            assertEquals(TRACE_ID, exception.traceId());
        } finally {
            server.stop(0);
        }
    }
}
