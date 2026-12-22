package com.antonstrokov.j_aide.core.dto.health;

public enum AiProviderHealthDiagnosticCode {
    NONE,
    PROVIDER_UNREACHABLE,
    MODEL_NOT_FOUND,
    MODEL_TRIAL_FAILED,
    INVALID_PROVIDER_RESPONSE,
    PROVIDER_HTTP_ERROR
}
