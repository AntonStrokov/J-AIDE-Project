package com.antonstrokov.jaide.plugin.client;

import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.dto.backend.JaideBackendExplainRequest;
import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplainRequest;
import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplainResponse;
import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplanation;
import com.antonstrokov.jaide.plugin.dto.explain.JaideExplainRequest;
import com.antonstrokov.jaide.plugin.dto.explain.JaideExplainResponse;
import com.antonstrokov.jaide.plugin.dto.explain.JaideExplanation;
import com.antonstrokov.jaide.plugin.dto.health.JaideHealthResponse;
import com.antonstrokov.jaide.plugin.dto.improve.JaideBackendImproveRequest;
import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveRequest;
import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveResponse;
import com.antonstrokov.jaide.plugin.dto.improve.JaideImprovement;
import com.antonstrokov.jaide.plugin.dto.tests.JaideBackendTestGenerationRequest;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationRequest;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationResponse;
import com.antonstrokov.jaide.plugin.factory.error.JaideBackendErrorExplainRequestFactory;
import com.antonstrokov.jaide.plugin.factory.explain.JaideBackendExplainRequestFactory;
import com.antonstrokov.jaide.plugin.factory.improve.JaideBackendImproveRequestFactory;
import com.antonstrokov.jaide.plugin.factory.tests.JaideBackendTestGenerationRequestFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;

import java.io.IOException;
import java.net.http.HttpRequest;

@Service(Service.Level.APP)
public final class JaideBackendClient implements Disposable {
    private static final Logger log = Logger.getInstance(JaideBackendClient.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JaideBackendTransport backendTransport = new JaideBackendTransport();
    private final JaideBackendExplainRequestFactory backendRequestFactory = new JaideBackendExplainRequestFactory();
    private final JaideBackendImproveRequestFactory improveRequestFactory = new JaideBackendImproveRequestFactory();
    private final JaideBackendErrorExplainRequestFactory errorExplainRequestFactory =
            new JaideBackendErrorExplainRequestFactory();
    private final JaideBackendTestGenerationRequestFactory testGenerationRequestFactory =
            new JaideBackendTestGenerationRequestFactory();

    public static JaideBackendClient getInstance() {
        return ApplicationManager.getApplication().getService(JaideBackendClient.class);
    }

    @Override
    public void dispose() {
        backendTransport.shutdownNow();
    }

    public JaideExplanation explain(JaideExplainRequest request) throws IOException, InterruptedException {
        final String requestBody = buildExplainRequestBody(request);

        log.info("Sending explain request to backend, requestBodyLength=" + requestBody.length());

        final HttpRequest httpRequest = buildExplainHttpRequest(requestBody);

        final String responseBody = send(httpRequest);

        log.info("Explain response received, responseBodyLength=" + responseBody.length());

        return parseExplanation(responseBody);
    }

    public JaideImprovement improve(JaideImproveRequest request) throws IOException, InterruptedException {
        final String requestBody = buildImproveRequestBody(request);

        log.info("Sending improve request to backend, requestBodyLength=" + requestBody.length());

        final HttpRequest httpRequest = buildImproveHttpRequest(requestBody);

        final String responseBody = send(httpRequest);

        log.info("Improve response received, responseBodyLength=" + responseBody.length());

        return parseImprovement(responseBody);
    }

    public JaideTestGenerationResponse generateTests(JaideTestGenerationRequest request)
            throws IOException, InterruptedException {
        final String requestBody = buildTestGenerationRequestBody(request);

        log.info("Sending test generation request to backend, requestBodyLength=" + requestBody.length());

        final HttpRequest httpRequest = buildTestGenerationHttpRequest(requestBody);

        final String responseBody = send(httpRequest);

        log.info("Test generation response received, responseBodyLength=" + responseBody.length());

        return parseTestGenerationResponse(responseBody);
    }

    public JaideErrorExplanation explainError(JaideErrorExplainRequest request)
            throws IOException, InterruptedException {
        final String requestBody = buildErrorExplainRequestBody(request);

        log.info("Sending explain error request to backend, requestBodyLength=" + requestBody.length());

        final HttpRequest httpRequest = buildErrorExplainHttpRequest(requestBody);

        final String responseBody = send(httpRequest);

        log.info("Explain error response received, responseBodyLength=" + responseBody.length());

        return parseErrorExplanation(responseBody);
    }

    public JaideHealthResponse checkAiHealth()
            throws IOException, InterruptedException {
        final HttpRequest httpRequest =
                backendTransport.buildGetRequest(
                        JaideConstants.AI_HEALTH_URL + "?diagnostics=true"
                );

        final String responseBody = send(httpRequest);

        log.info("AI health response received, responseBodyLength="
                + responseBody.length());

        return objectMapper.readValue(
                responseBody,
                JaideHealthResponse.class
        );
    }

    private String buildExplainRequestBody(JaideExplainRequest request) throws IOException {
        final JaideBackendExplainRequest backendRequest = backendRequestFactory.create(request);

        return objectMapper.writeValueAsString(backendRequest);
    }

    private String buildImproveRequestBody(JaideImproveRequest request) throws IOException {
        final JaideBackendImproveRequest backendRequest = improveRequestFactory.create(request);

        return objectMapper.writeValueAsString(backendRequest);
    }

    private String buildTestGenerationRequestBody(JaideTestGenerationRequest request) throws IOException {
        final JaideBackendTestGenerationRequest backendRequest = testGenerationRequestFactory.create(request);

        return objectMapper.writeValueAsString(backendRequest);
    }

    private String buildErrorExplainRequestBody(JaideErrorExplainRequest request) throws IOException {
        final JaideErrorExplainRequest backendRequest = errorExplainRequestFactory.create(request);

        return objectMapper.writeValueAsString(backendRequest);
    }

    private HttpRequest buildExplainHttpRequest(String requestBody) {
        return buildJsonPostRequest(JaideConstants.EXPLAIN_URL, requestBody);
    }

    private HttpRequest buildImproveHttpRequest(String requestBody) {
        return buildJsonPostRequest(JaideConstants.IMPROVE_URL, requestBody);
    }

    private HttpRequest buildTestGenerationHttpRequest(String requestBody) {
        return buildJsonPostRequest(JaideConstants.TESTS_URL, requestBody);
    }

    private HttpRequest buildErrorExplainHttpRequest(String requestBody) {
        return buildJsonPostRequest(JaideConstants.EXPLAIN_ERROR_URL, requestBody);
    }

    private HttpRequest buildJsonPostRequest(String url, String requestBody) {
        return backendTransport.buildJsonPostRequest(url, requestBody);
    }

    private String send(HttpRequest request) throws IOException, InterruptedException {
        return backendTransport.send(request);
    }

    private JaideExplanation parseExplanation(String responseBody) throws IOException {
        final JaideExplainResponse explainResponse = objectMapper.readValue(
                responseBody,
                JaideExplainResponse.class
        );

        if (explainResponse.explanation() == null) {
            return new JaideExplanation(
                    "Summary not found",
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }

        return explainResponse.explanation();
    }

    private JaideImprovement parseImprovement(String responseBody) throws IOException {
        final JaideImproveResponse improveResponse = objectMapper.readValue(
                responseBody,
                JaideImproveResponse.class
        );

        if (improveResponse.improvement() == null) {
            return new JaideImprovement(
                    "Improvement not found",
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }

        return improveResponse.improvement();
    }

    private JaideTestGenerationResponse parseTestGenerationResponse(String responseBody)
            throws IOException {
        return objectMapper.readValue(responseBody, JaideTestGenerationResponse.class);
    }

    private JaideErrorExplanation parseErrorExplanation(String responseBody) throws IOException {
        final JaideErrorExplainResponse errorExplainResponse = objectMapper.readValue(
                responseBody,
                JaideErrorExplainResponse.class
        );

        if (errorExplainResponse.errorExplanation() == null) {
            return new JaideErrorExplanation(
                    "Error explanation not found",
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }

        return errorExplainResponse.errorExplanation();
    }
}
