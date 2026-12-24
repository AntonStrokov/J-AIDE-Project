package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.dto.common.SupportedLanguage;
import com.antonstrokov.j_aide.core.dto.error.AiErrorExplainResult;
import com.antonstrokov.j_aide.core.dto.error.StructuredErrorExplanationResponse;
import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.explain.StructuredExplainResponse;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveResponse;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.antonstrokov.j_aide.core.dto.tests.StructuredTestGenerationResponse;
import com.antonstrokov.j_aide.core.util.JsonResponseNormalizer;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

import static com.antonstrokov.j_aide.core.util.Constants.ERROR_EXPLANATION_OPERATION;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_CAUSE;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_FIX;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.EXPLAIN_OPERATION;
import static com.antonstrokov.j_aide.core.util.Constants.IMPROVE_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.IMPROVE_OPERATION;
import static com.antonstrokov.j_aide.core.util.Constants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.Constants.LOW_CONFIDENCE;
import static com.antonstrokov.j_aide.core.util.Constants.RAW_RESPONSE_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.SMART_MODE;
import static com.antonstrokov.j_aide.core.util.Constants.TEST_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.TEST_GENERATION_OPERATION;
import static com.antonstrokov.j_aide.core.util.Constants.UNKNOWN_VALUE;
import static com.antonstrokov.j_aide.core.util.Constants.UNSTRUCTURED_RESPONSE_SUMMARY;

@Service
public class AiService {

    private final OllamaChatModel model;
    private final AiRequestValidator requestValidator;
    private final AiResponseParser responseParser;
    private final AiRetryExecutor retryExecutor;

    public AiService(OllamaChatModel model, AiProperties aiProperties, ObjectMapper objectMapper) {
        this.model = model;
        this.requestValidator = new AiRequestValidator(aiProperties);
        this.responseParser = new AiResponseParser(objectMapper);
        this.retryExecutor = new AiRetryExecutor(this::askModel);
    }

    private AiExplainResult buildFallbackResult(String rawResponse, String effectiveMode, String effectiveLanguage) {
        final StructuredExplainResponse fallback = new StructuredExplainResponse();
        fallback.setSummary(UNSTRUCTURED_RESPONSE_SUMMARY);
        fallback.setDetails(rawResponse);
        fallback.setComplexity(UNKNOWN_VALUE);
        fallback.setSuggestion(RAW_RESPONSE_HINT);

        return new AiExplainResult(fallback, rawResponse, effectiveMode, effectiveLanguage, false);
    }

    private AiImproveResult buildImproveFallbackResult(String rawResponse, String effectiveMode,
                                                       String effectiveLanguage) {
        final StructuredImproveResponse fallback = new StructuredImproveResponse();
        fallback.setSummary(UNSTRUCTURED_RESPONSE_SUMMARY);
        fallback.setImprovedCode("");
        fallback.setChanges(List.of(RAW_RESPONSE_HINT));
        fallback.setRiskHint(IMPROVE_FALLBACK_RISK);
        fallback.setConfidence(LOW_CONFIDENCE);

        return new AiImproveResult(fallback, rawResponse, effectiveMode, effectiveLanguage, false);
    }

    private AiTestGenerationResult buildTestGenerationFallbackResult(
            String rawResponse,
            String effectiveMode,
            String effectiveLanguage
    ) {
        final StructuredTestGenerationResponse fallback = new StructuredTestGenerationResponse();
        fallback.setSummary(UNSTRUCTURED_RESPONSE_SUMMARY);
        fallback.setTestCode("");
        fallback.setTestFramework(UNKNOWN_VALUE);
        fallback.setCoveredScenarios(List.of(RAW_RESPONSE_HINT));
        fallback.setRiskHint(TEST_FALLBACK_RISK);
        fallback.setConfidence(LOW_CONFIDENCE);

        return new AiTestGenerationResult(fallback, rawResponse, effectiveMode, effectiveLanguage, false);
    }

    private AiErrorExplainResult buildErrorExplainFallbackResult(String rawResponse, String effectiveMode,
                                                                 String effectiveLanguage) {
        final StructuredErrorExplanationResponse fallback = new StructuredErrorExplanationResponse();
        fallback.setSummary(UNSTRUCTURED_RESPONSE_SUMMARY);
        fallback.setLikelyCause(ERROR_FALLBACK_CAUSE);
        fallback.setWhereToLook(RAW_RESPONSE_HINT);
        fallback.setSuggestedFixes(List.of(ERROR_FALLBACK_FIX));
        fallback.setRiskHint(ERROR_FALLBACK_RISK);
        fallback.setConfidence(LOW_CONFIDENCE);

        return new AiErrorExplainResult(fallback, rawResponse, effectiveMode, effectiveLanguage, false);
    }

    public AiExplainResult explain(
            String code,
            String mode,
            String language,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion) {

        requestValidator.validateAiRequestInput(
                code,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName,
                pluginVersion,
                ideVersion
        );

        final String effectiveMode = resolveMode(mode);

        final String effectiveLanguage = resolveLanguage(language).name().toLowerCase(Locale.ROOT);

        final String prompt = AiPromptBuilder.buildPrompt(
                effectiveMode,
                code,
                effectiveLanguage,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName
        );

        final String response = askModel(prompt);

        return parseWithRetry(
                response,
                prompt,
                shouldRetry(effectiveMode),
                effectiveMode,
                effectiveLanguage
        );
    }

    public AiImproveResult improve(
            String code,
            String mode,
            String language,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        requestValidator.validateAiRequestInput(
                code,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName,
                pluginVersion,
                ideVersion
        );

        final String effectiveMode = resolveMode(mode);

        final String effectiveLanguage = resolveLanguage(language).name().toLowerCase(Locale.ROOT);

        final String prompt = AiPromptBuilder.buildImprovePrompt(
                code,
                effectiveLanguage,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName
        );

        final String response = askModel(prompt);

        return parseImproveWithRetry(
                response,
                prompt,
                shouldRetry(effectiveMode),
                effectiveMode,
                effectiveLanguage
        );
    }

    public AiTestGenerationResult generateTests(
            String code,
            String structuralContext,
            String mode,
            String language,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        requestValidator.validateAiRequestInput(
                code,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName,
                pluginVersion,
                ideVersion
        );

        requestValidator.validateStructuralContext(structuralContext);

        final String effectiveMode = resolveMode(mode);

        final String effectiveLanguage = resolveLanguage(language).name().toLowerCase(Locale.ROOT);

        final String prompt = AiPromptBuilder.buildTestGenerationPrompt(
                code,
                structuralContext,
                effectiveLanguage,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName
        );

        final String response = askModel(prompt);

        return parseTestGenerationWithRetry(
                response,
                prompt,
                shouldRetry(effectiveMode),
                effectiveMode,
                effectiveLanguage
        );
    }

    public AiErrorExplainResult explainError(
            String errorText,
            String mode,
            String language,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        requestValidator.validateErrorRequestInput(
                errorText, fileName, lineStart, lineEnd,
                projectName, moduleName, pluginVersion, ideVersion
        );

        final String effectiveMode = resolveMode(mode);

        final String effectiveLanguage = resolveLanguage(language).name().toLowerCase(Locale.ROOT);

        final String prompt = AiPromptBuilder.buildErrorExplainPrompt(
                errorText,
                effectiveLanguage,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName
        );

        final String response = askModel(prompt);

        return parseErrorExplainWithRetry(
                response,
                prompt,
                shouldRetry(effectiveMode),
                effectiveMode,
                effectiveLanguage
        );
    }

    private SupportedLanguage resolveLanguage(String language) {
        if (language == null || language.isBlank()) {
            return SupportedLanguage.JAVA;
        }

        return switch (language.toLowerCase(Locale.ROOT)) {
            case JAVA_LANGUAGE -> SupportedLanguage.JAVA;
            case "kotlin" -> SupportedLanguage.KOTLIN;
            case "sql" -> SupportedLanguage.SQL;
            case "xml" -> SupportedLanguage.XML;
            case "javascript", "js" -> SupportedLanguage.JAVASCRIPT;
            default -> SupportedLanguage.PLAIN_TEXT;
        };
    }

    private String askModel(String prompt) {
        final String response = model.chat(prompt);
        return JsonResponseNormalizer.normalizeJsonCandidate(response);
    }

    private AiExplainResult parseWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        return retryExecutor.execute(
                response, prompt, shouldRetry, EXPLAIN_OPERATION,
                candidate -> responseParser.parseExplainResponse(candidate, effectiveMode, effectiveLanguage),
                candidate -> buildFallbackResult(candidate, effectiveMode, effectiveLanguage),
                result -> result.setRetried(true)
        );
    }

    private AiImproveResult parseImproveWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        return retryExecutor.execute(
                response, prompt, shouldRetry, IMPROVE_OPERATION,
                candidate -> responseParser.parseImproveResponse(candidate, effectiveMode, effectiveLanguage),
                candidate -> buildImproveFallbackResult(candidate, effectiveMode, effectiveLanguage),
                result -> result.setRetried(true)
        );
    }

    private AiTestGenerationResult parseTestGenerationWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        return retryExecutor.execute(
                response, prompt, shouldRetry, TEST_GENERATION_OPERATION,
                candidate -> responseParser.parseTestGenerationResponse(candidate, effectiveMode, effectiveLanguage),
                candidate -> buildTestGenerationFallbackResult(candidate, effectiveMode, effectiveLanguage),
                result -> result.setRetried(true)
        );
    }


    private AiErrorExplainResult parseErrorExplainWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        return retryExecutor.execute(
                response, prompt, shouldRetry, ERROR_EXPLANATION_OPERATION,
                candidate -> responseParser.parseErrorExplanationResponse(candidate, effectiveMode, effectiveLanguage),
                candidate -> buildErrorExplainFallbackResult(candidate, effectiveMode, effectiveLanguage),
                result -> result.setRetried(true)
        );
    }

    private String resolveMode(String mode) {
        return (mode == null || mode.isBlank()) ? SMART_MODE : mode.toUpperCase();
    }

    private boolean shouldRetry(String effectiveMode) {
        return SMART_MODE.equals(effectiveMode);
    }
}
