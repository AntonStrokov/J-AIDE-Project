package com.antonstrokov.jaide.plugin.ui.health;

import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.antonstrokov.jaide.plugin.dto.health.JaideHealthResponse;
import com.antonstrokov.jaide.plugin.dto.health.JaideHealthStatus;

public final class JaideAiHealthGuidanceBuilder {

    private static final String MODEL_NOT_FOUND = "MODEL_NOT_FOUND";
    private static final String PROVIDER_UNREACHABLE = "PROVIDER_UNREACHABLE";
    private static final String PROVIDER_HTTP_ERROR = "PROVIDER_HTTP_ERROR";

    public String build(JaideHealthResponse response) {
        if (response == null || response.backendStatus() != JaideHealthStatus.READY) {
            return null;
        }

        if (response.providerStatus() == JaideHealthStatus.FAILED &&
                response.modelStatus() == JaideHealthStatus.UNKNOWN) {
            return buildProviderFailureGuidance(response.diagnosticCode());
        }

        if (response.providerStatus() == JaideHealthStatus.READY &&
                response.modelStatus() == JaideHealthStatus.FAILED &&
                MODEL_NOT_FOUND.equals(response.diagnosticCode())) {
            return buildMissingModelGuidance(response.configuredModel());
        }

        return null;
    }

    private static String buildProviderFailureGuidance(String diagnosticCode) {
        if (PROVIDER_HTTP_ERROR.equals(diagnosticCode)) {
            return JaideUiLabels.AI_PROVIDER_HTTP_ERROR_GUIDANCE;
        }
        if (PROVIDER_UNREACHABLE.equals(diagnosticCode)) {
            return JaideUiLabels.AI_PROVIDER_UNREACHABLE_GUIDANCE;
        }
        return null;
    }

    private static String buildMissingModelGuidance(String configuredModel) {
        if (configuredModel == null || configuredModel.isBlank()) {
            return JaideUiLabels.AI_MODEL_NOT_FOUND_WITHOUT_NAME_GUIDANCE;
        }
        return JaideUiLabels.AI_MODEL_NOT_FOUND_GUIDANCE.formatted(configuredModel);
    }
}
