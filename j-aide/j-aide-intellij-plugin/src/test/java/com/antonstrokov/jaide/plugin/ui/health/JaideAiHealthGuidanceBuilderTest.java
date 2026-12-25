package com.antonstrokov.jaide.plugin.ui.health;

import com.antonstrokov.jaide.plugin.dto.health.JaideHealthResponse;
import com.antonstrokov.jaide.plugin.dto.health.JaideHealthStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.antonstrokov.jaide.plugin.util.TestConstants.FUTURE_DIAGNOSTIC_CODE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.MODEL_NOT_FOUND_CODE;
import static com.antonstrokov.jaide.plugin.dto.health.JaideHealthStatus.FAILED;
import static com.antonstrokov.jaide.plugin.dto.health.JaideHealthStatus.READY;
import static com.antonstrokov.jaide.plugin.dto.health.JaideHealthStatus.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideAiHealthGuidanceBuilderTest {

    private static final String PROVIDER_VERSION = "test-version";
    private static final String HUMAN_READABLE_MESSAGE = "Human-readable wording can change.";
    private static final String RETRY_LABEL = "Retry";
    private static final String MODEL_TRIAL_FAILED_CODE = "MODEL_TRIAL_FAILED";
    private static final String NONE_CODE = "NONE";
    private static final String PROVIDER_UNREACHABLE_CODE = "PROVIDER_UNREACHABLE";
    private static final String INVALID_PROVIDER_RESPONSE_CODE = "INVALID_PROVIDER_RESPONSE";
    private static final String OLLAMA_PULL_COMMAND = "ollama pull";
    private static final String BASE_URL_TEXT = "base URL";
    private static final String PROVIDER_HTTP_ERROR_CODE = "PROVIDER_HTTP_ERROR";
    private static final long RESPONSE_TIME_MS = 12L;
    private static final String UNEXPECTED_GUIDANCE_TEMPLATE = "Unexpected guidance for code: %s";
    private static final String OLLAMA_PULL_COMMAND_TEMPLATE = "ollama pull %s";
    private static final String MODEL_UNAVAILABLE_MESSAGE_TEMPLATE = "Configured AI model is not available: %s";

    private static final String MODEL = "jaide-test-model:custom";

    private final JaideAiHealthGuidanceBuilder guidanceBuilder =
            new JaideAiHealthGuidanceBuilder();

    @Test
    void shouldBuildCommandForConfiguredModelRegardlessOfMessageWording() {
        final JaideHealthResponse response = new JaideHealthResponse(
                READY,
                READY,
                FAILED,
                PROVIDER_VERSION,
                RESPONSE_TIME_MS,
                HUMAN_READABLE_MESSAGE,
                MODEL_NOT_FOUND_CODE,
                MODEL
        );

        final String guidance = guidanceBuilder.build(response);

        assertNotNull(guidance);
        assertTrue(guidance.contains(OLLAMA_PULL_COMMAND_TEMPLATE.formatted(MODEL)));
        assertTrue(guidance.contains(RETRY_LABEL));
    }

    @Test
    void shouldNotOfferDownloadAfterTrialFailure() {
        final JaideHealthResponse response = healthResponse(
                READY,
                READY,
                FAILED,
                MODEL_TRIAL_FAILED_CODE,
                MODEL
        );

        assertNull(guidanceBuilder.build(response));
    }

    @Test
    void shouldNotOfferDownloadForOtherOrMissingDiagnosticCodes() {
        final String[] diagnosticCodes = {
                null,
                NONE_CODE,
                PROVIDER_UNREACHABLE_CODE,
                INVALID_PROVIDER_RESPONSE_CODE,
                FUTURE_DIAGNOSTIC_CODE
        };

        for (String diagnosticCode : diagnosticCodes) {
            final JaideHealthResponse response = healthResponse(
                    READY,
                    READY,
                    FAILED,
                    diagnosticCode,
                    MODEL
            );

            assertNull(
                    guidanceBuilder.build(response),
                    UNEXPECTED_GUIDANCE_TEMPLATE.formatted(diagnosticCode)
            );
        }
    }

    @Test
    void shouldExplainMissingModelNameWithoutInventingCommand() {
        final String[] modelNames = {null, "", " "};

        for (String modelName : modelNames) {
            final JaideHealthResponse response = healthResponse(
                    READY,
                    READY,
                    FAILED,
                    MODEL_NOT_FOUND_CODE,
                    modelName
            );

            final String guidance = guidanceBuilder.build(response);

            assertNotNull(guidance);
            assertTrue(guidance.contains("backend configuration"));
            assertFalse(guidance.contains(OLLAMA_PULL_COMMAND));
        }
    }

    @Test
    void shouldNotOfferDownloadForContradictoryStatuses() {
        final List<JaideHealthResponse> responses = List.of(
                healthResponse(FAILED, READY, FAILED, MODEL_NOT_FOUND_CODE, MODEL),
                healthResponse(READY, FAILED, FAILED, MODEL_NOT_FOUND_CODE, MODEL),
                healthResponse(READY, READY, READY, MODEL_NOT_FOUND_CODE, MODEL),
                healthResponse(READY, READY, UNKNOWN, MODEL_NOT_FOUND_CODE, MODEL)
        );

        for (JaideHealthResponse response : responses) {
            assertNull(
                    guidanceBuilder.build(response),
                    response.toString()
            );
        }
    }

    @Test
    void shouldReturnNoGuidanceForMissingResponse() {
        assertNull(guidanceBuilder.build(null));
    }

    @Test
    void shouldBuildProviderGuidanceRegardlessOfMessageWording() {
        final JaideHealthResponse response = new JaideHealthResponse(
                READY,
                FAILED,
                UNKNOWN,
                null,
                RESPONSE_TIME_MS,
                HUMAN_READABLE_MESSAGE,
                PROVIDER_UNREACHABLE_CODE,
                MODEL
        );

        final String guidance = guidanceBuilder.build(response);

        assertNotNull(guidance);
        assertTrue(guidance.contains("Ollama"));
        assertTrue(guidance.contains(BASE_URL_TEXT));
        assertTrue(guidance.contains(RETRY_LABEL));
        assertFalse(guidance.contains(OLLAMA_PULL_COMMAND));
    }

    @Test
    void shouldNotGuideProviderRecoveryForContradictoryStatuses() {
        final String code = PROVIDER_UNREACHABLE_CODE;

        final List<JaideHealthResponse> responses = List.of(
                healthResponse(FAILED, FAILED, UNKNOWN, code, MODEL),
                healthResponse(READY, READY, UNKNOWN, code, MODEL),
                healthResponse(READY, FAILED, READY, code, MODEL),
                healthResponse(READY, FAILED, FAILED, code, MODEL),
                healthResponse(null, FAILED, UNKNOWN, code, MODEL),
                healthResponse(READY, null, UNKNOWN, code, MODEL),
                healthResponse(READY, FAILED, null, code, MODEL)
        );

        for (JaideHealthResponse response : responses) {
            assertNull(
                    guidanceBuilder.build(response),
                    response.toString()
            );
        }
    }

    @Test
    void shouldNotGuideProviderRecoveryWithoutMatchingDiagnosticCode() {
        final String[] diagnosticCodes = {
                null,
                "",
                NONE_CODE,
                MODEL_NOT_FOUND_CODE,
                MODEL_TRIAL_FAILED_CODE,
                INVALID_PROVIDER_RESPONSE_CODE,
                FUTURE_DIAGNOSTIC_CODE
        };

        for (String diagnosticCode : diagnosticCodes) {
            final JaideHealthResponse response = healthResponse(
                    READY,
                    FAILED,
                    UNKNOWN,
                    diagnosticCode,
                    MODEL
            );

            assertNull(
                    guidanceBuilder.build(response),
                    UNEXPECTED_GUIDANCE_TEMPLATE.formatted(diagnosticCode)
            );
        }
    }

    @Test
    void shouldBuildHttpErrorGuidanceRegardlessOfMessageWording() {
        final JaideHealthResponse response = new JaideHealthResponse(
                READY,
                FAILED,
                UNKNOWN,
                null,
                RESPONSE_TIME_MS,
                HUMAN_READABLE_MESSAGE,
                PROVIDER_HTTP_ERROR_CODE,
                MODEL
        );

        final String guidance = guidanceBuilder.build(response);

        assertNotNull(guidance);
        assertTrue(guidance.contains("HTTP"));
        assertTrue(guidance.contains(BASE_URL_TEXT));
        assertTrue(guidance.contains("logs"));
        assertTrue(guidance.contains(RETRY_LABEL));
        assertFalse(guidance.contains(OLLAMA_PULL_COMMAND));
    }

    @Test
    void shouldNotGuideHttpErrorForContradictoryStatuses() {
        final String code = PROVIDER_HTTP_ERROR_CODE;

        final List<JaideHealthResponse> responses = List.of(
                healthResponse(FAILED, FAILED, UNKNOWN, code, MODEL),
                healthResponse(READY, READY, UNKNOWN, code, MODEL),
                healthResponse(READY, FAILED, READY, code, MODEL),
                healthResponse(READY, FAILED, FAILED, code, MODEL),
                healthResponse(null, FAILED, UNKNOWN, code, MODEL),
                healthResponse(READY, null, UNKNOWN, code, MODEL),
                healthResponse(READY, FAILED, null, code, MODEL)
        );

        for (JaideHealthResponse response : responses) {
            assertNull(
                    guidanceBuilder.build(response),
                    response.toString()
            );
        }
    }

    private JaideHealthResponse healthResponse(
            JaideHealthStatus backendStatus,
            JaideHealthStatus providerStatus,
            JaideHealthStatus modelStatus,
            String diagnosticCode,
            String configuredModel
    ) {
        return new JaideHealthResponse(
                backendStatus,
                providerStatus,
                modelStatus,
                PROVIDER_VERSION,
                RESPONSE_TIME_MS,
                MODEL_UNAVAILABLE_MESSAGE_TEMPLATE.formatted(configuredModel),
                diagnosticCode,
                configuredModel
        );
    }
}
