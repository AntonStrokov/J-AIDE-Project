package com.antonstrokov.j_aide.core.service;

import dev.langchain4j.model.input.PromptTemplate;

import java.util.Map;

import static com.antonstrokov.j_aide.core.util.Constants.FIELD_CODE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_ERROR_TEXT;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LINE_END;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LINE_START;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_MODULE_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_PROJECT_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_STRUCTURAL_CONTEXT;
import static com.antonstrokov.j_aide.core.util.Constants.NOT_PROVIDED;
import static com.antonstrokov.j_aide.core.util.Constants.RETRY_PROMPT_TEMPLATE;

final class AiPromptBuilder {

    private AiPromptBuilder() {
    }

    static String buildPrompt(
            String effectiveMode,
            String code,
            String effectiveLanguage,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName
    ) {
        final PromptTemplate template = AiPromptTemplates.resolveTemplate(effectiveMode);

        return template.apply(Map.of(
                FIELD_CODE, code,
                FIELD_LANGUAGE, effectiveLanguage,
                FIELD_FILE_NAME, safeText(fileName),
                FIELD_LINE_START, safeNumber(lineStart),
                FIELD_LINE_END, safeNumber(lineEnd),
                FIELD_PROJECT_NAME, safeText(projectName),
                FIELD_MODULE_NAME, safeText(moduleName)
        )).text();
    }

    static String buildImprovePrompt(
            String code,
            String effectiveLanguage,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName
    ) {
        final PromptTemplate template = AiPromptTemplates.resolveImproveTemplate();

        return template.apply(Map.of(
                FIELD_CODE, code,
                FIELD_LANGUAGE, effectiveLanguage,
                FIELD_FILE_NAME, safeText(fileName),
                FIELD_LINE_START, safeNumber(lineStart),
                FIELD_LINE_END, safeNumber(lineEnd),
                FIELD_PROJECT_NAME, safeText(projectName),
                FIELD_MODULE_NAME, safeText(moduleName)
        )).text();
    }

    static String buildTestGenerationPrompt(
            String code,
            String structuralContext,
            String effectiveLanguage,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName
    ) {
        final PromptTemplate template = AiPromptTemplates.resolveTestGenerationTemplate(effectiveLanguage);

        return template.apply(Map.of(
                FIELD_CODE, code,
                FIELD_STRUCTURAL_CONTEXT, safeText(structuralContext),
                FIELD_LANGUAGE, effectiveLanguage,
                FIELD_FILE_NAME, safeText(fileName),
                FIELD_LINE_START, safeNumber(lineStart),
                FIELD_LINE_END, safeNumber(lineEnd),
                FIELD_PROJECT_NAME, safeText(projectName),
                FIELD_MODULE_NAME, safeText(moduleName)
        )).text();
    }

    static String buildErrorExplainPrompt(
            String errorText,
            String effectiveLanguage,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName
    ) {
        final PromptTemplate template = AiPromptTemplates.resolveErrorExplainTemplate();

        return template.apply(Map.of(
                FIELD_ERROR_TEXT, errorText,
                FIELD_LANGUAGE, effectiveLanguage,
                FIELD_FILE_NAME, safeText(fileName),
                FIELD_LINE_START, safeNumber(lineStart),
                FIELD_LINE_END, safeNumber(lineEnd),
                FIELD_PROJECT_NAME, safeText(projectName),
                FIELD_MODULE_NAME, safeText(moduleName)
        )).text();
    }

    static String buildRetryPrompt(String prompt) {
        return RETRY_PROMPT_TEMPLATE.formatted(prompt);
    }

    private static String safeText(String value) {
        return value == null ? NOT_PROVIDED : value;
    }

    private static String safeNumber(Integer value) {
        return value == null ? NOT_PROVIDED : value.toString();
    }
}
