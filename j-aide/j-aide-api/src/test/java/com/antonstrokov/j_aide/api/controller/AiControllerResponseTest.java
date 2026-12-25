package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.error.ErrorExplainRequest;
import com.antonstrokov.j_aide.api.dto.error.ErrorExplainResponse;
import com.antonstrokov.j_aide.api.dto.explain.ExplainRequest;
import com.antonstrokov.j_aide.api.dto.explain.ExplainResponse;
import com.antonstrokov.j_aide.core.dto.error.AiErrorExplainResult;
import com.antonstrokov.j_aide.core.dto.error.StructuredErrorExplanationResponse;
import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.explain.StructuredExplainResponse;
import com.antonstrokov.j_aide.core.service.AiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static com.antonstrokov.j_aide.api.util.TestConstants.FAST_MODE;
import static com.antonstrokov.j_aide.api.util.TestConstants.HIGH_CONFIDENCE;
import static com.antonstrokov.j_aide.api.util.TestConstants.HTTP_TEST_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.IDE_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.api.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.NO_RISK;
import static com.antonstrokov.j_aide.api.util.TestConstants.PROJECT_NAME;
import static com.antonstrokov.j_aide.api.util.TestSupport.createAiController;
import static com.antonstrokov.j_aide.api.util.TestSupport.createErrorExplainRequest;
import static com.antonstrokov.j_aide.api.util.TestSupport.createExplainRequest;
import static com.antonstrokov.j_aide.api.util.TestSupport.stubErrorExplain;
import static com.antonstrokov.j_aide.api.util.TestSupport.stubExplain;
import static com.antonstrokov.j_aide.api.util.TestSupport.withTraceId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class AiControllerResponseTest {

    private static final String TRACE_ID = "test-trace-id";
    private static final String LINE_RANGE = "1-1";
    private static final String EXPLAIN_SUMMARY = "Example explanation";
    private static final String EXPLAIN_DETAILS = "An empty example class";
    private static final String COMPLEXITY = "easy";
    private static final String ERROR_TEXT = "IllegalStateException: example";
    private static final String ERROR_SUMMARY = "Example error";
    private static final String LIKELY_CAUSE = "Invalid state";
    private static final String WHERE_TO_LOOK = "Example method";
    private static final String SUGGESTED_FIX = "Validate the state";

    @ParameterizedTest
    @CsvSource({"java, true", "plain_text, false"})
    void shouldPreserveExplainResponseContext(String effectiveLanguage, boolean supportedLanguage) {
        final AiService aiService = mock(AiService.class);
        final AiController controller = createAiController(aiService, HTTP_TEST_VERSION);
        final ExplainRequest request = createExplainRequest();
        final StructuredExplainResponse explanation = new StructuredExplainResponse();
        explanation.setSummary(EXPLAIN_SUMMARY);
        explanation.setDetails(EXPLAIN_DETAILS);
        explanation.setComplexity(COMPLEXITY);
        explanation.setConfidence(HIGH_CONFIDENCE);
        stubExplain(aiService, request, new AiExplainResult(explanation, null, FAST_MODE, effectiveLanguage, true));

        final ExplainResponse response = withTraceId(TRACE_ID, () -> controller.explain(request));

        assertTrue(response.isSuccess());
        assertNull(response.getRawJson());
        assertEquals(explanation, response.getExplanation());
        assertEquals(HTTP_TEST_VERSION, response.getMetadata().getBackendVersion());
        assertEquals(TRACE_ID, response.getMetadata().getTraceId());
        assertTrue(response.getMetadata().getRetried());
        assertNotNull(response.getMetadata().getResponseTimeMs());
        assertEquals(FAST_MODE, response.getEffectiveContext().getMode());
        assertEquals(effectiveLanguage, response.getEffectiveContext().getLanguage());
        assertEquals(supportedLanguage, response.getEffectiveContext().isSupportedLanguage());
        assertEquals(LINE_RANGE, response.getFileContext().getLineRange());
        assertEquals(JAVA_FILE_NAME, response.getFileContext().getFileName());
        assertEquals(PROJECT_NAME, response.getFileContext().getProjectName());
        assertEquals(MODULE_NAME, response.getFileContext().getModuleName());
        assertEquals(JAVA_LANGUAGE, response.getRequestContext().getRequestLanguage());
        assertEquals(FAST_MODE, response.getRequestContext().getRequestMode());
        assertEquals(JAVA_FILE_NAME, response.getRequestContext().getRequestFileName());
        assertEquals(PROJECT_NAME, response.getRequestContext().getRequestProjectName());
        assertEquals(MODULE_NAME, response.getRequestContext().getRequestModuleName());
        assertEquals(HTTP_TEST_VERSION, response.getRequestContext().getRequestPluginVersion());
        assertEquals(IDE_VERSION, response.getRequestContext().getRequestIdeVersion());
    }

    @Test
    void shouldPreserveErrorExplanationResponse() {
        final AiService aiService = mock(AiService.class);
        final AiController controller = createAiController(aiService, HTTP_TEST_VERSION);
        final ErrorExplainRequest request = createErrorExplainRequest(ERROR_TEXT);
        final StructuredErrorExplanationResponse explanation = new StructuredErrorExplanationResponse();
        explanation.setSummary(ERROR_SUMMARY);
        explanation.setLikelyCause(LIKELY_CAUSE);
        explanation.setWhereToLook(WHERE_TO_LOOK);
        explanation.setSuggestedFixes(List.of(SUGGESTED_FIX));
        explanation.setRiskHint(NO_RISK);
        explanation.setConfidence(HIGH_CONFIDENCE);
        stubErrorExplain(aiService, request,
                new AiErrorExplainResult(explanation, null, FAST_MODE, JAVA_LANGUAGE, true));

        final ErrorExplainResponse response = withTraceId(TRACE_ID, () -> controller.explainError(request));

        assertTrue(response.isSuccess());
        assertNull(response.getRawJson());
        assertEquals(ERROR_SUMMARY, response.getErrorExplanation().getSummary());
        assertEquals(LIKELY_CAUSE, response.getErrorExplanation().getLikelyCause());
        assertEquals(WHERE_TO_LOOK, response.getErrorExplanation().getWhereToLook());
        assertEquals(List.of(SUGGESTED_FIX), response.getErrorExplanation().getSuggestedFixes());
        assertEquals(NO_RISK, response.getErrorExplanation().getRiskHint());
        assertEquals(HIGH_CONFIDENCE, response.getErrorExplanation().getConfidence());
        assertEquals(TRACE_ID, response.getMetadata().getTraceId());
        assertEquals(HTTP_TEST_VERSION, response.getMetadata().getBackendVersion());
        assertTrue(response.getMetadata().getRetried());
    }
}
