package com.antonstrokov.jaide.plugin.client;

import com.intellij.openapi.diagnostic.Logger;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class JaideBackendTransport {
    private static final Logger log = Logger.getInstance(JaideBackendTransport.class);

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration AI_REQUEST_TIMEOUT = Duration.ofSeconds(75);
    private static final Duration AI_SETUP_TIMEOUT = Duration.ofSeconds(210);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();

    private static final String CONTENT_TYPE_HEADER = "Content-Type";
    private static final String APPLICATION_JSON = "application/json";

    public HttpRequest buildJsonPostRequest(String url, String requestBody) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(AI_REQUEST_TIMEOUT)
                .header(CONTENT_TYPE_HEADER, APPLICATION_JSON)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
    }

    public HttpRequest buildGetRequest(String url) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(AI_SETUP_TIMEOUT)
                .GET()
                .build();
    }

    public String send(HttpRequest request) throws IOException, InterruptedException {
        log.info("Sending HTTP request to " + request.uri());

        final long startedAt = System.currentTimeMillis();

        final HttpResponse<String> response = sendWithDeadline(request);

        final long responseTimeMs = System.currentTimeMillis() - startedAt;
        final int statusCode = response.statusCode();

        if (statusCode < 200 || statusCode >= 300) {
            log.warn("Backend returned error response, statusCode=" + statusCode
                    + ", responseTimeMs=" + responseTimeMs
                    + ", responseBodyLength=" + getLength(response.body()));

            final String traceId = response.headers().firstValue("X-Trace-Id").orElse(null);
            throw new JaideBackendException(statusCode, response.body(), traceId);
        }

        log.info("Backend returned successful response, statusCode=" + statusCode
                + ", responseTimeMs=" + responseTimeMs
                + ", responseBodyLength=" + getLength(response.body()));

        return response.body();
    }

    private int getLength(String value) {
        return value == null ? 0 : value.length();
    }

    private HttpResponse<String> sendWithDeadline(HttpRequest request)
            throws IOException, InterruptedException {
        final Duration timeout = request.timeout().orElse(AI_SETUP_TIMEOUT);
        final var pending = httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString());

        try {
            return pending.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
        } catch (TimeoutException ex) {
            pending.cancel(true);
            throw new HttpTimeoutException("Backend response exceeded " + timeout);
        } catch (InterruptedException ex) {
            pending.cancel(true);
            throw ex;
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof IOException ioException) {
                throw ioException;
            }
            throw new IOException("Backend request failed", ex.getCause());
        }
    }

    void shutdownNow() {
        httpClient.shutdownNow();
    }
}
