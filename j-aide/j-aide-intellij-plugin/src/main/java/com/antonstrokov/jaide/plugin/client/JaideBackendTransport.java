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

import static com.antonstrokov.jaide.plugin.config.JaideConstants.APPLICATION_JSON;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.BACKEND_REQUEST_FAILED_MESSAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.BACKEND_TIMEOUT_MESSAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.CONTENT_TYPE_HEADER;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.HTTP_ERROR_RESPONSE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.HTTP_REQUEST_LOG;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.HTTP_RESPONSE_LOG;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.HTTP_SUCCESS_RESPONSE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.TRACE_ID_HEADER;
import static java.net.HttpURLConnection.HTTP_MULT_CHOICE;
import static java.net.HttpURLConnection.HTTP_OK;

public class JaideBackendTransport {

    private static final Logger LOG = Logger.getInstance(JaideBackendTransport.class);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration AI_REQUEST_TIMEOUT = Duration.ofSeconds(75);
    private static final Duration AI_SETUP_TIMEOUT = Duration.ofSeconds(210);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();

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
        LOG.info(HTTP_REQUEST_LOG.formatted(request.uri()));

        final long startedAt = System.currentTimeMillis();
        final HttpResponse<String> response = sendWithDeadline(request);
        final long responseTimeMs = System.currentTimeMillis() - startedAt;
        final int statusCode = response.statusCode();

        if (!isSuccessfulStatus(statusCode)) {
            LOG.warn(HTTP_RESPONSE_LOG.formatted(HTTP_ERROR_RESPONSE, statusCode,
                    responseTimeMs, getLength(response.body())));

            final String traceId = response.headers().firstValue(TRACE_ID_HEADER).orElse(null);
            throw new JaideBackendException(statusCode, response.body(), traceId);
        }

        LOG.info(HTTP_RESPONSE_LOG.formatted(HTTP_SUCCESS_RESPONSE, statusCode,
                responseTimeMs, getLength(response.body())));

        return response.body();
    }

    private boolean isSuccessfulStatus(int statusCode) {
        return statusCode >= HTTP_OK && statusCode < HTTP_MULT_CHOICE;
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
            throw new HttpTimeoutException(BACKEND_TIMEOUT_MESSAGE.formatted(timeout));
        } catch (InterruptedException ex) {
            pending.cancel(true);
            throw ex;
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof IOException ioException) {
                throw ioException;
            }
            throw new IOException(BACKEND_REQUEST_FAILED_MESSAGE, ex.getCause());
        }
    }

    void shutdownNow() {
        httpClient.shutdownNow();
    }
}
