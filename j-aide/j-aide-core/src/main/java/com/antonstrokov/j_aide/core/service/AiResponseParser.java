package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.dto.error.AiErrorExplainResult;
import com.antonstrokov.j_aide.core.dto.error.StructuredErrorExplanationResponse;
import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.explain.StructuredExplainResponse;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveResponse;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.antonstrokov.j_aide.core.dto.tests.StructuredTestGenerationResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import static com.antonstrokov.j_aide.core.util.Constants.DEFAULT_RISK_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_CHANGES;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_COMPLEXITY;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_CONFIDENCE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_COVERED_SCENARIOS;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_DETAILS;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_IMPROVED_CODE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_INPUT_TYPE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LIKELY_CAUSE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_RISK_HINT;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_SUGGESTED_FIXES;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_SUMMARY;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_TEST_CODE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_TEST_FRAMEWORK;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_WHERE_TO_LOOK;
import static com.antonstrokov.j_aide.core.util.Constants.MISSING_AI_FIELD_MESSAGE;

final class AiResponseParser {

    private final ObjectMapper objectMapper;

    AiResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    AiExplainResult parseExplainResponse(String response, String effectiveMode, String effectiveLanguage)
            throws JsonProcessingException {
        final StructuredExplainResponse structured =
                objectMapper.readValue(response, StructuredExplainResponse.class);
        validateExplainResponse(structured);
        return new AiExplainResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    AiImproveResult parseImproveResponse(String response, String effectiveMode, String effectiveLanguage)
            throws JsonProcessingException {
        final StructuredImproveResponse structured =
                objectMapper.readValue(response, StructuredImproveResponse.class);
        validateImproveResponse(structured);
        return new AiImproveResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    AiTestGenerationResult parseTestGenerationResponse(String response, String effectiveMode, String effectiveLanguage)
            throws JsonProcessingException {
        final StructuredTestGenerationResponse structured =
                objectMapper.readValue(response, StructuredTestGenerationResponse.class);
        validateTestGenerationResponse(structured);
        return new AiTestGenerationResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    AiErrorExplainResult parseErrorExplanationResponse(String response, String effectiveMode, String effectiveLanguage)
            throws JsonProcessingException {
        final StructuredErrorExplanationResponse structured =
                objectMapper.readValue(response, StructuredErrorExplanationResponse.class);
        validateErrorExplanationResponse(structured);
        return new AiErrorExplainResult(structured, null, effectiveMode, effectiveLanguage, false);
    }

    private void validateExplainResponse(StructuredExplainResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getDetails(), FIELD_DETAILS);
        validateRequiredAiField(structured.getComplexity(), FIELD_COMPLEXITY);
        validateRequiredAiField(structured.getInputType(), FIELD_INPUT_TYPE);
    }

    private void validateImproveResponse(StructuredImproveResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getImprovedCode(), FIELD_IMPROVED_CODE);
        validateRequiredAiField(structured.getRiskHint(), FIELD_RISK_HINT);
        validateRequiredAiField(structured.getConfidence(), FIELD_CONFIDENCE);

        if (structured.getChanges() == null) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(FIELD_CHANGES));
        }
    }

    private void validateTestGenerationResponse(StructuredTestGenerationResponse structured) {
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

    private void validateErrorExplanationResponse(StructuredErrorExplanationResponse structured) {
        validateRequiredAiField(structured.getSummary(), FIELD_SUMMARY);
        validateRequiredAiField(structured.getLikelyCause(), FIELD_LIKELY_CAUSE);
        validateRequiredAiField(structured.getWhereToLook(), FIELD_WHERE_TO_LOOK);
        validateRequiredAiField(structured.getRiskHint(), FIELD_RISK_HINT);
        validateRequiredAiField(structured.getConfidence(), FIELD_CONFIDENCE);

        if (structured.getSuggestedFixes() == null) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(FIELD_SUGGESTED_FIXES));
        }
    }

    private void validateRequiredAiField(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new RuntimeException(MISSING_AI_FIELD_MESSAGE.formatted(fieldName));
        }
    }
}
