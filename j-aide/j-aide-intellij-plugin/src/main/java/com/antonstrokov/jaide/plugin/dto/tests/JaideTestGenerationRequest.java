package com.antonstrokov.jaide.plugin.dto.tests;

import com.antonstrokov.jaide.plugin.model.JaideExplainMode;

public record JaideTestGenerationRequest(
        String code,
        String structuralContext,
        String surroundingContext,
        JaideExplainMode mode,
        String fileName,
        String sourceLanguage,
        Integer lineStart,
        Integer lineEnd,
        String projectName,
        String moduleName,
        String ideVersion
) {
}
