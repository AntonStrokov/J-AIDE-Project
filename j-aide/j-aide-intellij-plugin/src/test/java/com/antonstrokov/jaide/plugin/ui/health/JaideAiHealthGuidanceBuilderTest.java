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

    private static final String MODEL = "jaide-test-model:custom";

    private final JaideAiHealthGuidanceBuilder guidanceBuilder =
            new JaideAiHealthGuidanceBuilder();

    @Test
    void shouldBuildCommandForConfiguredModelRegardlessOfMessageWording() {
        final JaideHealthResponse response = new JaideHealthResponse(
                READY,
                READY,
                FAILED,
                "test-version",
                12L,
                "Human-readable wording can change.",
                MODEL_NOT_FOUND_CODE,
                MODEL
        );

        final String guidance = guidanceBuilder.build(response);

        assertNotNull(guidance);
        assertTrue(guidance.contains("ollama pull " + MODEL));
        assertTrue(guidance.contains("Retry"));
    }

    @Test
    void shouldNotOfferDownloadAfterTrialFailure() {
        final JaideHealthResponse response = healthResponse(
                READY,
                READY,
                FAILED,
                "MODEL_TRIAL_FAILED",
                MODEL
        );

        assertNull(guidanceBuilder.build(response));
    }

    @Test
    void shouldNotOfferDownloadForOtherOrMissingDiagnosticCodes() {
        final String[] diagnosticCodes = {
                null,
                "NONE",
                "PROVIDER_UNREACHABLE",
                "INVALID_PROVIDER_RESPONSE",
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
                    "Unexpected guidance for code: " + diagnosticCode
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
            assertFalse(guidance.contains("ollama pull"));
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
                12L,
                "Human-readable wording can change.",
                "PROVIDER_UNREACHABLE",
                MODEL
        );

        final String guidance = guidanceBuilder.build(response);

        assertNotNull(guidance);
        assertTrue(guidance.contains("Ollama"));
        assertTrue(guidance.contains("base URL"));
        assertTrue(guidance.contains("Retry"));
        assertFalse(guidance.contains("ollama pull"));
    }

    @Test
    void shouldNotGuideProviderRecoveryForContradictoryStatuses() {
        final String code = "PROVIDER_UNREACHABLE";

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
                "NONE",
                MODEL_NOT_FOUND_CODE,
                "MODEL_TRIAL_FAILED",
                "INVALID_PROVIDER_RESPONSE",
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
                    "Unexpected guidance for code: " + diagnosticCode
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
                12L,
                "Human-readable wording can change.",
                "PROVIDER_HTTP_ERROR",
                MODEL
        );

        final String guidance = guidanceBuilder.build(response);

        assertNotNull(guidance);
        assertTrue(guidance.contains("HTTP"));
        assertTrue(guidance.contains("base URL"));
        assertTrue(guidance.contains("logs"));
        assertTrue(guidance.contains("Retry"));
        assertFalse(guidance.contains("ollama pull"));
    }

    @Test
    void shouldNotGuideHttpErrorForContradictoryStatuses() {
        final String code = "PROVIDER_HTTP_ERROR";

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
                "test-version",
                12L,
                "Configured AI model is not available: " + configuredModel,
                diagnosticCode,
                configuredModel
        );
    }
}
