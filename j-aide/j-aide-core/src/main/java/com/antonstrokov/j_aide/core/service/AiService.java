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
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.antonstrokov.j_aide.core.util.Constants.BLANK_FIELD_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.DEFAULT_RISK_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_CAUSE;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_FIX;
import static com.antonstrokov.j_aide.core.util.Constants.ERROR_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_CHANGES;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_CODE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_COMPLEXITY;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_CONFIDENCE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_COVERED_SCENARIOS;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_DETAILS;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_ERROR_TEXT;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_IDE_VERSION;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_IMPROVED_CODE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_INPUT_TYPE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LIKELY_CAUSE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LINE_END;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LINE_START;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_MODULE_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_PLUGIN_VERSION;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_PROJECT_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_RISK_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_STRUCTURAL_CONTEXT;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_SUGGESTED_FIXES;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_SUMMARY;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_TEST_CODE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_TEST_FRAMEWORK;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_WHERE_TO_LOOK;
import static com.antonstrokov.j_aide.core.util.Constants.IMPROVE_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.Constants.LOW_CONFIDENCE;
import static com.antonstrokov.j_aide.core.util.Constants.MISSING_AI_FIELD_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.NOT_PROVIDED;
import static com.antonstrokov.j_aide.core.util.Constants.RAW_RESPONSE_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.RETRY_PROMPT_TEMPLATE;
import static com.antonstrokov.j_aide.core.util.Constants.SMART_MODE;
import static com.antonstrokov.j_aide.core.util.Constants.TEST_FALLBACK_RISK;
import static com.antonstrokov.j_aide.core.util.Constants.UNKNOWN_VALUE;
import static com.antonstrokov.j_aide.core.util.Constants.UNSTRUCTURED_RESPONSE_SUMMARY;

@Service
public class AiService {

    private static final Logger LOG = LoggerFactory.getLogger(AiService.class);
    private final OllamaChatModel model;
    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;

    public AiService(OllamaChatModel model, AiProperties aiProperties, ObjectMapper objectMapper) {
        this.model = model;
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
    }

    private void validateStructuredResponse(StructuredExplainResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getDetails(), FIELD_DETAILS);
        validateRequiredAiField(structured.getComplexity(), FIELD_COMPLEXITY);
        validateRequiredAiField(structured.getInputType(), FIELD_INPUT_TYPE);
    }

    private void validateStructuredImproveResponse(StructuredImproveResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getImprovedCode(), FIELD_IMPROVED_CODE);
        validateRequiredAiField(structured.getRiskHint(), FIELD_RISK_HINT);
        validateRequiredAiField(structured.getConfidence(), FIELD_CONFIDENCE);

        if (structured.getChanges() == null) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(FIELD_CHANGES));
        }
    }

    private void validateStructuredTestGenerationResponse(StructuredTestGenerationResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getTestCode(), FIELD_TEST_CODE);
        validateRequiredAiField(structured.getTestFramework(), FIELD_TEST_FRAMEWORK);
        validateRequiredAiField(structured.getConfidence(), FIELD_CONFIDENCE);

        if (structured.getRiskHint() == null || structured.getRiskHint().isBlank()) {
            structured.setRiskHint(DEFAULT_RISK_HINT);
        }

        if (structured.getCoveredScenarios() == null) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(FIELD_COVERED_SCENARIOS));
        }
    }

    private void validateStructuredErrorExplanationResponse(StructuredErrorExplanationResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getLikelyCause(), FIELD_LIKELY_CAUSE);
        validateRequiredAiField(structured.getWhereToLook(), FIELD_WHERE_TO_LOOK);
        validateRequiredAiField(structured.getRiskHint(), FIELD_RISK_HINT);
        validateRequiredAiField(structured.getConfidence(), FIELD_CONFIDENCE);

        if (structured.getSuggestedFixes() == null) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(FIELD_SUGGESTED_FIXES));
        }
    }

    private StructuredExplainResponse parseStructuredResponse(String response) throws Exception {
        final StructuredExplainResponse structured =
                objectMapper.readValue(response, StructuredExplainResponse.class);

        validateStructuredResponse(structured);

        return structured;
    }

    private StructuredImproveResponse parseStructuredImproveResponse(String response) throws Exception {
        final StructuredImproveResponse structured =
                objectMapper.readValue(response, StructuredImproveResponse.class);

        validateStructuredImproveResponse(structured);

        return structured;
    }

    private StructuredTestGenerationResponse parseStructuredTestGenerationResponse(String response) throws Exception {
        final StructuredTestGenerationResponse structured =
                objectMapper.readValue(response, StructuredTestGenerationResponse.class);

        validateStructuredTestGenerationResponse(structured);

        return structured;
    }

    private StructuredErrorExplanationResponse parseStructuredErrorExplanationResponse(String response)
            throws Exception {
        final StructuredErrorExplanationResponse structured =
                objectMapper.readValue(response, StructuredErrorExplanationResponse.class);

        validateStructuredErrorExplanationResponse(structured);

        return structured;
    }

    private String normalizeJsonCandidate(String response) {
        response = response.replace("```json", "")
                .replace("```", "")
                .trim();

        final int start = response.indexOf("{\"summary\"");
        final int end = response.lastIndexOf('}');

        if (start != -1 && end != -1 && start < end) {
            response = response.substring(start, end + 1);
        }

        return response;
    }

    private String buildRetryPrompt(String prompt) {
        return RETRY_PROMPT_TEMPLATE.formatted(prompt);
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

    private AiExplainResult tryParseResponse(String response, String effectiveMode, String effectiveLanguage)
            throws Exception {
        final StructuredExplainResponse structured = parseStructuredResponse(response);
        return new AiExplainResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    private AiImproveResult tryParseImproveResponse(String response, String effectiveMode, String effectiveLanguage)
            throws Exception {
        final StructuredImproveResponse structured = parseStructuredImproveResponse(response);
        return new AiImproveResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    private AiTestGenerationResult tryParseTestGenerationResponse(
            String response,
            String effectiveMode,
            String effectiveLanguage
    ) throws Exception {
        final StructuredTestGenerationResponse structured = parseStructuredTestGenerationResponse(response);
        return new AiTestGenerationResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    private AiErrorExplainResult tryParseErrorExplanationResponse(String response, String effectiveMode,
                                                                  String effectiveLanguage) throws Exception {
        final StructuredErrorExplanationResponse structured = parseStructuredErrorExplanationResponse(response);
        return new AiErrorExplainResult(structured, null, effectiveMode, effectiveLanguage, false);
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

        validateAiRequestInput(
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

        final String prompt = buildPrompt(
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
        validateAiRequestInput(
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

        final String prompt = buildImprovePrompt(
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
        validateAiRequestInput(
                code,
                fileName,
                lineStart,
                lineEnd,
                projectName,
                moduleName,
                pluginVersion,
                ideVersion
        );

        validateStructuralContext(structuralContext);

        final String effectiveMode = resolveMode(mode);

        final SupportedLanguage resolvedLanguage = resolveLanguage(language);
        final String effectiveLanguage = resolvedLanguage.name().toLowerCase(Locale.ROOT);

        final String prompt = buildTestGenerationPrompt(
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
        validateErrorText(errorText);
        validateLineRange(lineStart, lineEnd);
        validateOptionalTextField(fileName, FIELD_FILE_NAME);
        validateOptionalTextField(projectName, FIELD_PROJECT_NAME);
        validateOptionalTextField(moduleName, FIELD_MODULE_NAME);
        validateOptionalTextField(pluginVersion, FIELD_PLUGIN_VERSION);
        validateOptionalTextField(ideVersion, FIELD_IDE_VERSION);

        final String effectiveMode = resolveMode(mode);

        final SupportedLanguage resolvedLanguage = resolveLanguage(language);
        final String effectiveLanguage = resolvedLanguage.name().toLowerCase(Locale.ROOT);

        final String prompt = buildErrorExplainPrompt(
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

    private void validateOptionalTextField(String value, String fieldName) {
        if (value != null && value.isBlank()) {
            throw new IllegalArgumentException(BLANK_FIELD_MESSAGE.formatted(fieldName));
        }
    }

    private void validateLineRange(Integer lineStart, Integer lineEnd) {
        if (lineStart != null && lineStart < 1) {
            throw new IllegalArgumentException("lineStart must be >= 1");
        }

        if (lineEnd != null && lineEnd < 1) {
            throw new IllegalArgumentException("lineEnd must be >= 1");
        }

        if (lineStart != null && lineEnd != null && lineStart > lineEnd) {
            throw new IllegalArgumentException("lineStart must be <= lineEnd");
        }
    }

    private void validateCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Code is empty");
        }

        final int maxCodeLength = aiProperties.limits().codeMaxLength();

        LOG.info("Configured maxCodeLength={}", maxCodeLength);

        if (code.length() > maxCodeLength) {
            throw new IllegalArgumentException("Code is too long");
        }
    }

    private void validateErrorText(String errorText) {
        if (errorText == null || errorText.isBlank()) {
            throw new IllegalArgumentException("Error text is empty");
        }

        final int maxErrorLength = aiProperties.limits().errorMaxLength();

        LOG.info("Configured maxErrorTextLength={}", maxErrorLength);

        if (errorText.length() > maxErrorLength) {
            throw new IllegalArgumentException("Error text is too long");
        }
    }

    private void validateStructuralContext(String structuralContext) {
        if (structuralContext == null || structuralContext.isBlank()) {
            return;
        }

        final int maxStructuralContextLength =
                aiProperties.limits().structuralContextMaxLength();

        LOG.info(
                "Configured maxStructuralContextLength={}",
                maxStructuralContextLength
        );

        if (structuralContext.length() > maxStructuralContextLength) {
            throw new IllegalArgumentException("Structural context is too long");
        }
    }

    private void validateAiRequestInput(
            String code,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        validateCode(code);
        validateLineRange(lineStart, lineEnd);
        validateOptionalTextField(fileName, FIELD_FILE_NAME);
        validateOptionalTextField(projectName, FIELD_PROJECT_NAME);
        validateOptionalTextField(moduleName, FIELD_MODULE_NAME);
        validateOptionalTextField(pluginVersion, FIELD_PLUGIN_VERSION);
        validateOptionalTextField(ideVersion, FIELD_IDE_VERSION);
    }

    private void validateRequiredAiField(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(fieldName));
        }
    }

    private String askModel(String prompt) {
        final String response = model.chat(prompt);
        return normalizeJsonCandidate(response);
    }

    private String buildPrompt(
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

    private String buildImprovePrompt(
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

    private String buildTestGenerationPrompt(
            String code,
            String structuralContext,
            String effectiveLanguage,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName
    ) {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate(effectiveLanguage);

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

    private String buildErrorExplainPrompt(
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

    private String safeText(String value) {
        return value == null ? NOT_PROVIDED : value;
    }

    private String safeNumber(Integer value) {
        return value == null ? NOT_PROVIDED : value.toString();
    }

    private AiExplainResult parseWithRetry(
            String response,
            String prompt,
            boolean shouldRetry,
            String effectiveMode,
            String effectiveLanguage
    ) {
        try {
            return tryParseResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI response parsing failed, returning fallback without retry", e);

                return buildFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiExplainResult retryResult = tryParseResponse(retryResponse, effectiveMode, effectiveLanguage);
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
            return tryParseImproveResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI improve response parsing failed, returning fallback without retry", e);

                return buildImproveFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI improve response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiImproveResult retryResult = tryParseImproveResponse(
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
            return tryParseTestGenerationResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI test generation response parsing failed, returning fallback without retry", e);

                return buildTestGenerationFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI test generation response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiTestGenerationResult retryResult = tryParseTestGenerationResponse(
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
            return tryParseErrorExplanationResponse(response, effectiveMode, effectiveLanguage);

        } catch (Exception e) {
            if (!shouldRetry) {
                LOG.warn("AI error explanation response parsing failed, returning fallback without retry", e);

                return buildErrorExplainFallbackResult(response, effectiveMode, effectiveLanguage);
            }

            LOG.warn("First AI error explanation response parsing failed, retrying once", e);

            String retryResponse = null;

            try {
                final String retryPrompt = buildRetryPrompt(prompt);

                retryResponse = askModel(retryPrompt);

                final AiErrorExplainResult retryResult = tryParseErrorExplanationResponse(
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
