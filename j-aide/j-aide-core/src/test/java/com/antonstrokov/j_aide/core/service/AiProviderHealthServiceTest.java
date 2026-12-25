package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthResult;
import com.antonstrokov.j_aide.core.integration.ollama.OllamaClient;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaGenerateResponse;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaModelInfo;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaTagsResponse;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaVersionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.ConnectException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus.FAILED;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus.READY;
import static com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus.UNKNOWN;
import static com.antonstrokov.j_aide.core.util.TestSupport.createOllamaProperties;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiProviderHealthServiceTest {

    private static final String CONFIGURED_MODEL = "qwen2.5-coder:7b";
    private static final int OLLAMA_PORT = 11434;
    private static final long HEALTH_TIMEOUT_SECONDS = 60L;

    private static final String PROVIDER_VERSION = "test-version";
    private static final String AVAILABLE_MESSAGE = "AI provider and configured model are available.";
    private static final String READY_MESSAGE = "AI provider and configured model are ready.";
    private static final String TRIAL_PROMPT = "Reply with OK.";
    private static final String TRIAL_RESPONSE = "OK";

    private OllamaClient ollamaClient;
    private AiProviderHealthService service;

    private static Stream<Arguments> invalidModelLists() {
        return Stream.of(
                Arguments.of(
                        "Missing response",
                        null
                ),
                Arguments.of(
                        "Missing model list",
                        new OllamaTagsResponse(null)
                ),
                Arguments.of(
                        "Null model entry",
                        new OllamaTagsResponse(Collections.singletonList(null))
                ),
                Arguments.of(
                        "Model without name or identifier",
                        new OllamaTagsResponse(
                                List.of(mock(OllamaModelInfo.class))
                        )
                )
        );
    }

    @BeforeEach
    void setUp() {
        final AiProperties properties = createOllamaProperties(
                OLLAMA_PORT, CONFIGURED_MODEL, HEALTH_TIMEOUT_SECONDS);

        ollamaClient = mock(OllamaClient.class);

        final OllamaVersionResponse versionResponse =
                mock(OllamaVersionResponse.class);

        when(versionResponse.version()).thenReturn(PROVIDER_VERSION);
        when(ollamaClient.getVersion()).thenReturn(versionResponse);

        service = new AiProviderHealthService(ollamaClient, properties);
    }

    @Test
    void shouldReportMissingModelWithoutTrialGeneration() {
        when(ollamaClient.getModels())
                .thenReturn(new OllamaTagsResponse(List.of()));

        final AiProviderHealthResult result = service.getSetupHealthInfo();

        assertEquals(READY, result.backendStatus());
        assertEquals(READY, result.providerStatus());
        assertEquals(FAILED, result.modelStatus());
        assertEquals(
                AiProviderHealthDiagnosticCode.MODEL_NOT_FOUND,
                result.diagnosticCode()
        );
        assertEquals(CONFIGURED_MODEL, result.configuredModel());
        assertTrue(result.message().contains(CONFIGURED_MODEL));

        verify(ollamaClient).getModels();
        verify(ollamaClient, never()).generate(anyString());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidModelLists")
    void shouldReportInvalidResponseWithoutClaimingModelIsMissing(
            String scenario,
            OllamaTagsResponse tagsResponse
    ) {
        when(ollamaClient.getModels()).thenReturn(tagsResponse);

        final AiProviderHealthResult result = service.getSetupHealthInfo();

        assertEquals(READY, result.backendStatus());
        assertEquals(READY, result.providerStatus());
        assertEquals(UNKNOWN, result.modelStatus());
        assertEquals(
                AiProviderHealthDiagnosticCode.INVALID_PROVIDER_RESPONSE,
                result.diagnosticCode(),
                scenario
        );
        assertEquals(CONFIGURED_MODEL, result.configuredModel());

        verify(ollamaClient, never()).generate(anyString());
    }

    @Test
    void shouldDistinguishTrialFailureFromMissingModel() {
        final OllamaModelInfo modelInfo = mock(OllamaModelInfo.class);
        when(modelInfo.name()).thenReturn(CONFIGURED_MODEL);

        when(ollamaClient.getModels())
                .thenReturn(new OllamaTagsResponse(List.of(modelInfo)));
        when(ollamaClient.generate(anyString()))
                .thenThrow(new RestClientException("Trial generation failed"));

        final AiProviderHealthResult result = service.getSetupHealthInfo();

        assertEquals(READY, result.providerStatus());
        assertEquals(FAILED, result.modelStatus());
        assertEquals(
                AiProviderHealthDiagnosticCode.MODEL_TRIAL_FAILED,
                result.diagnosticCode()
        );
        assertEquals(CONFIGURED_MODEL, result.configuredModel());

        verify(ollamaClient).generate(anyString());
    }

    @ParameterizedTest(name = "versionRequestFails={0}, HTTP={1}")
    @CsvSource({
            "true, 404",
            "true, 500",
            "false, 404",
            "false, 500"
    })
    void shouldReportHttpErrorForProviderRequests(
            boolean versionRequestFails,
            int statusCode
    ) {
        final HttpStatus status = HttpStatus.valueOf(statusCode);
        final RestClientResponseException exception = status.is4xxClientError() ?
                new HttpClientErrorException(status) :
                new HttpServerErrorException(status);

        if (versionRequestFails) {
            when(ollamaClient.getVersion()).thenThrow(exception);
        } else {
            when(ollamaClient.getModels()).thenThrow(exception);
        }

        final AiProviderHealthResult result = service.getSetupHealthInfo();

        assertEquals(READY, result.backendStatus());
        assertEquals(FAILED, result.providerStatus());
        assertEquals(UNKNOWN, result.modelStatus());
        assertEquals(
                AiProviderHealthDiagnosticCode.PROVIDER_HTTP_ERROR,
                result.diagnosticCode()
        );
        assertEquals(CONFIGURED_MODEL, result.configuredModel());
        assertTrue(result.message().contains(String.valueOf(statusCode)));

        verify(ollamaClient, never()).generate(anyString());

        if (versionRequestFails) {
            verify(ollamaClient, never()).getModels();
        }
    }

    @Test
    void shouldKeepProviderUnreachableForConnectionFailure() {
        when(ollamaClient.getVersion())
                .thenThrow(new ResourceAccessException(
                        "Connection failed",
                        new ConnectException("Connection refused")
                ));

        final AiProviderHealthResult result = service.getSetupHealthInfo();

        assertEquals(READY, result.backendStatus());
        assertEquals(FAILED, result.providerStatus());
        assertEquals(UNKNOWN, result.modelStatus());
        assertEquals(
                AiProviderHealthDiagnosticCode.PROVIDER_UNREACHABLE,
                result.diagnosticCode()
        );
        assertEquals(CONFIGURED_MODEL, result.configuredModel());

        verify(ollamaClient, never()).getModels();
        verify(ollamaClient, never()).generate(anyString());
    }

    @Test
    void shouldReportAvailableModelWithoutTrialGeneration() {
        stubConfiguredModel();

        final AiProviderHealthResult result = service.getHealthInfo();

        assertEquals(READY, result.backendStatus());
        assertEquals(READY, result.providerStatus());
        assertEquals(READY, result.modelStatus());
        assertEquals(AiProviderHealthDiagnosticCode.NONE, result.diagnosticCode());
        assertEquals(PROVIDER_VERSION, result.providerVersion());
        assertEquals(CONFIGURED_MODEL, result.configuredModel());
        assertEquals(AVAILABLE_MESSAGE, result.message());
        verify(ollamaClient, never()).generate(anyString());
    }

    @Test
    void shouldReportReadyModelAfterSuccessfulTrial() {
        stubConfiguredModel();
        when(ollamaClient.generate(TRIAL_PROMPT))
                .thenReturn(new OllamaGenerateResponse(TRIAL_RESPONSE, true));

        final AiProviderHealthResult result = service.getSetupHealthInfo();

        assertEquals(READY, result.backendStatus());
        assertEquals(READY, result.providerStatus());
        assertEquals(READY, result.modelStatus());
        assertEquals(AiProviderHealthDiagnosticCode.NONE, result.diagnosticCode());
        assertEquals(PROVIDER_VERSION, result.providerVersion());
        assertEquals(CONFIGURED_MODEL, result.configuredModel());
        assertEquals(READY_MESSAGE, result.message());
        verify(ollamaClient).generate(TRIAL_PROMPT);
    }

    private void stubConfiguredModel() {
        final OllamaModelInfo modelInfo = mock(OllamaModelInfo.class);
        when(modelInfo.name()).thenReturn(CONFIGURED_MODEL);
        when(ollamaClient.getModels())
                .thenReturn(new OllamaTagsResponse(List.of(modelInfo)));
    }
}
