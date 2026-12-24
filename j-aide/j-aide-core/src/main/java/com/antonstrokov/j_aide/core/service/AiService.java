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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_CAUSE;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_FIX;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.IMPROVE_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.Constants.LOW_CONFIDENCE;
import static com.antonstrokov.j_aide.core.util.Constants.RAW_RESPONSE_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.SMART_MODE;
import static com.antonstrokov.j_aide.core.util.Constants.TEST_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.UNKNOWN_VALUE;
import static com.antonstrokov.j_aide.core.util.Constants.UNSTRUCTURED_RESPONSE_SUMMARY;

@Service
public class AiService {

    private static final Logger LOG = LoggerFactory.getLogger(AiService.class);
    private final OllamaChatModel model;
    private final AiRequestValidator requestValidator;
    private final AiResponseParser responseParser;

    public AiService(OllamaChatModel model, AiProperties aiProperties, ObjectMapper objectMapper) {
        this.model = model;
        this.requestValidator = new AiRequestValidator(aiProperties);
        this.responseParser = new AiResponseParser(objectMapper);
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

        final SupportedLanguage resolvedLanguage = resolveLanguage(language);
        final String effectiveLanguage = resolvedLanguage.name().toLowerCase(Locale.ROOT);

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

        final boolean shouldRetry = shouldRetry(effectiveMode);

        return parseWithRetry(
                response,
                prompt,
                shouldRetry,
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

        final SupportedLanguage resolvedLanguage = resolveLanguage(language);
        final String effectiveLanguage = resolvedLanguage.name().toLowerCase(Locale.ROOT);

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

        final boolean shouldRetry = shouldRetry(effectiveMode);

        return parseImproveWithRetry(
                response,
                prompt,
                shouldRetry,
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

        final SupportedLanguage resolvedLanguage = resolveLanguage(language);
        final String effectiveLanguage = resolvedLanguage.name().toLowerCase(Locale.ROOT);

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

        final boolean shouldRetry = shouldRetry(effectiveMode);

        return parseTestGenerationWithRetry(
                response,
                prompt,
                shouldRetry,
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

        final SupportedLanguage resolvedLanguage = resolveLanguage(language);
        final String effectiveLanguage = resolvedLanguage.name().toLowerCase(Locale.ROOT);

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

        final boolean shouldRetry = shouldRetry(effectiveMode);

        return parseErrorExplainWithRetry(
                response,
                prompt,
                shouldRetry,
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
        try {
            return responseParser.parseExplainResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI response parsing failed, returning fallback without retry", e);

                return buildFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = AiPromptBuilder.buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiExplainResult retryResult =
                        responseParser.parseExplainResponse(retryResponse, effectiveMode, effectiveLanguage);
                retryResult.setRetried(true);

                LOG.info("Retry succeeded and returned valid structured response");

                return retryResult;

            } catch (Exception retryException) {
                LOG.warn("Retry also failed, returning fallback", retryException);

                return buildFallbackResult(
                        retryResponse != null ? retryResponse : response,
                        effectiveMode,
                        effectiveLanguage
                );
            }
        }
    }

    private AiImproveResult parseImproveWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        try {
            return responseParser.parseImproveResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI improve response parsing failed, returning fallback without retry", e);

                return buildImproveFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI improve response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = AiPromptBuilder.buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiImproveResult retryResult = responseParser.parseImproveResponse(
                        retryResponse,
                        effectiveMode,
                        effectiveLanguage
                );
                retryResult.setRetried(true);

                LOG.info("Retry succeeded and returned valid structured improve response");

                return retryResult;

            } catch (Exception retryException) {
                LOG.warn("Improve retry also failed, returning fallback", retryException);

                return buildImproveFallbackResult(
                        retryResponse != null ? retryResponse : response,
                        effectiveMode,
                        effectiveLanguage
                );
            }
        }
    }

    private AiTestGenerationResult parseTestGenerationWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        try {
            return responseParser.parseTestGenerationResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI test generation response parsing failed, returning fallback without retry", e);

                return buildTestGenerationFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI test generation response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = AiPromptBuilder.buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiTestGenerationResult retryResult = responseParser.parseTestGenerationResponse(
                        retryResponse,
                        effectiveMode,
                        effectiveLanguage
                );
                retryResult.setRetried(true);

                LOG.info("Retry succeeded and returned valid structured test generation response");

                return retryResult;

            } catch (Exception retryException) {
                LOG.warn("Test generation retry also failed, returning fallback", retryException);

                return buildTestGenerationFallbackResult(
                        retryResponse != null ? retryResponse : response,
                        effectiveMode,
                        effectiveLanguage
                );
            }
        }
    }


    private AiErrorExplainResult parseErrorExplainWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        try {
            return responseParser.parseErrorExplanationResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI error explanation response parsing failed, returning fallback without retry", e);

                return buildErrorExplainFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI error explanation response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = AiPromptBuilder.buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiErrorExplainResult retryResult = responseParser.parseErrorExplanationResponse(
                        retryResponse,
                        effectiveMode,
                        effectiveLanguage
                );
                retryResult.setRetried(true);

                LOG.info("Retry succeeded and returned valid structured error explanation response");

                return retryResult;

            } catch (Exception retryException) {
                LOG.warn("Error explanation retry also failed, returning fallback", retryException);

                return buildErrorExplainFallbackResult(
                        retryResponse != null ? retryResponse : response,
                        effectiveMode,
                        effectiveLanguage
                );
            }
        }
    }

    private String resolveMode(String mode) {
        return (mode == null || mode.isBlank()) ? SMART_MODE : mode.toUpperCase();
    }

    private boolean shouldRetry(String effectiveMode) {
        return SMART_MODE.equals(effectiveMode);
    }
}
