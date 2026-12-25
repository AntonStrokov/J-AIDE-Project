package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthResult;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus;
import com.antonstrokov.j_aide.core.integration.ollama.OllamaClient;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaGenerateResponse;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaTagsResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode.INVALID_PROVIDER_RESPONSE;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode.MODEL_NOT_FOUND;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode.MODEL_TRIAL_FAILED;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode.NONE;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode.PROVIDER_HTTP_ERROR;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode.PROVIDER_UNREACHABLE;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus.FAILED;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus.READY;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus.UNKNOWN;
import static com.antonstrokov.j_aide.core.util.Constants.INVALID_MODEL_LIST_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.MODEL_AVAILABLE_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.MODEL_NOT_AVAILABLE_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.MODEL_READY_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.MODEL_TRIAL_FAILED_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.MODEL_TRIAL_PROMPT;
import static com.antonstrokov.j_aide.core.util.Constants.PROVIDER_HTTP_ERROR_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.PROVIDER_HTTP_ERROR_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.PROVIDER_UNREACHABLE_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.PROVIDER_UNREACHABLE_MESSAGE;

@Service
public class AiProviderHealthService {

    private static final Logger LOG = LoggerFactory.getLogger(AiProviderHealthService.class);

    private final OllamaClient ollamaClient;
    private final AiProperties aiProperties;

    public AiProviderHealthService(
            OllamaClient ollamaClient,
            AiProperties aiProperties
    ) {
        this.ollamaClient = ollamaClient;
        this.aiProperties = aiProperties;
    }

    public AiProviderHealthResult getHealthInfo() {
        return checkHealth(false);
    }

    public AiProviderHealthResult getSetupHealthInfo() {
        return checkHealth(true);
    }

    private AiProviderHealthResult checkHealth(boolean runTrialGeneration) {
        final long startedAt = System.currentTimeMillis();
        final String configuredModel = aiProperties.ollama().model();

        try {
            final var versionResponse = ollamaClient.getVersion();
            final OllamaTagsResponse tagsResponse = ollamaClient.getModels();
            final String providerVersion = versionResponse == null ? null : versionResponse.version();

            return checkModelHealth(tagsResponse, providerVersion, configuredModel, startedAt, runTrialGeneration);
        } catch (RestClientResponseException ex) {
            return handleHttpError(ex, configuredModel, startedAt);
        } catch (RestClientException ex) {
            return handleConnectionError(ex, configuredModel, startedAt);
        }
    }

    private AiProviderHealthResult checkModelHealth(
            OllamaTagsResponse tagsResponse,
            String providerVersion,
            String configuredModel,
            long startedAt,
            boolean runTrialGeneration
    ) {
        if (!hasValidModelList(tagsResponse)) {
            return createProviderReadyResult(UNKNOWN, providerVersion, startedAt,
                    INVALID_MODEL_LIST_MESSAGE, INVALID_PROVIDER_RESPONSE, configuredModel);
        }

        if (!isConfiguredModelAvailable(tagsResponse)) {
            return createProviderReadyResult(FAILED, providerVersion, startedAt,
                    MODEL_NOT_AVAILABLE_MESSAGE.formatted(configuredModel), MODEL_NOT_FOUND, configuredModel);
        }

        if (runTrialGeneration && !isConfiguredModelReady()) {
            return createProviderReadyResult(FAILED, providerVersion, startedAt,
                    MODEL_TRIAL_FAILED_MESSAGE.formatted(configuredModel), MODEL_TRIAL_FAILED, configuredModel);
        }

        final String message = runTrialGeneration ? MODEL_READY_MESSAGE : MODEL_AVAILABLE_MESSAGE;
        return createProviderReadyResult(READY, providerVersion, startedAt, message, NONE, configuredModel);
    }

    private AiProviderHealthResult handleHttpError(
            RestClientResponseException exception,
            String configuredModel,
            long startedAt
    ) {
        final int statusCode = exception.getStatusCode().value();
        final String baseUrl = aiProperties.ollama().baseUrl();

        LOG.warn(PROVIDER_HTTP_ERROR_LOG, baseUrl, statusCode, exception);

        return createProviderFailedResult(startedAt,
                PROVIDER_HTTP_ERROR_MESSAGE.formatted(statusCode, baseUrl), PROVIDER_HTTP_ERROR, configuredModel);
    }

    private AiProviderHealthResult handleConnectionError(
            RestClientException exception,
            String configuredModel,
            long startedAt
    ) {
        final String baseUrl = aiProperties.ollama().baseUrl();

        LOG.warn(PROVIDER_UNREACHABLE_LOG, baseUrl, exception);

        return createProviderFailedResult(startedAt,
                PROVIDER_UNREACHABLE_MESSAGE.formatted(baseUrl), PROVIDER_UNREACHABLE, configuredModel);
    }

    private AiProviderHealthResult createProviderReadyResult(
            AiProviderHealthStatus modelStatus,
            String providerVersion,
            long startedAt,
            String message,
            AiProviderHealthDiagnosticCode diagnosticCode,
            String configuredModel
    ) {
        return new AiProviderHealthResult(
                READY,
                READY,
                modelStatus,
                providerVersion,
                System.currentTimeMillis() - startedAt,
                message,
                diagnosticCode,
                configuredModel
        );
    }

    private AiProviderHealthResult createProviderFailedResult(
            long startedAt,
            String message,
            AiProviderHealthDiagnosticCode diagnosticCode,
            String configuredModel
    ) {
        return new AiProviderHealthResult(
                READY,
                FAILED,
                UNKNOWN,
                null,
                System.currentTimeMillis() - startedAt,
                message,
                diagnosticCode,
                configuredModel
        );
    }

    private boolean isConfiguredModelAvailable(OllamaTagsResponse tagsResponse) {
        if (tagsResponse == null || tagsResponse.models() == null) {
            return false;
        }

        final String configuredModel = aiProperties.ollama().model();

        return tagsResponse.models().stream()
                .anyMatch(modelInfo -> modelInfo != null &&
                        (configuredModel.equals(modelInfo.name()) ||
                                configuredModel.equals(modelInfo.model())));
    }

    private boolean isSuccessfulTrialResponse(OllamaGenerateResponse response) {
        return response != null &&
                Boolean.TRUE.equals(response.done()) &&
                response.response() != null &&
                !response.response().isBlank();
    }

    private boolean isConfiguredModelReady() {
        try {
            final OllamaGenerateResponse response = ollamaClient.generate(MODEL_TRIAL_PROMPT);

            return isSuccessfulTrialResponse(response);
        } catch (RestClientException exception) {
            return false;
        }
    }

    private boolean hasValidModelList(OllamaTagsResponse response) {
        return response != null &&
                response.models() != null &&
                response.models().stream().allMatch(modelInfo ->
                        modelInfo != null &&
                                (hasText(modelInfo.name()) ||
                                        hasText(modelInfo.model()))
                );
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
