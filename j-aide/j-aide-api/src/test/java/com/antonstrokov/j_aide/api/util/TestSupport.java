package com.antonstrokov.j_aide.api.util;

import com.antonstrokov.j_aide.api.controller.AiController;
import com.antonstrokov.j_aide.api.dto.error.ErrorExplainRequest;
import com.antonstrokov.j_aide.api.dto.explain.ExplainRequest;
import com.antonstrokov.j_aide.api.dto.improve.ImproveRequest;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationRequest;
import com.antonstrokov.j_aide.api.handler.GlobalExceptionHandler;
import com.antonstrokov.j_aide.core.config.AppProperties;
import com.antonstrokov.j_aide.core.dto.error.AiErrorExplainResult;
import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveChangeFact;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveResponse;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.antonstrokov.j_aide.core.dto.tests.StructuredTestGenerationResponse;
import com.antonstrokov.j_aide.core.service.AiService;
import org.slf4j.MDC;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.function.Supplier;

import static com.antonstrokov.j_aide.api.util.TestConstants.APP_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.EXAMPLE_CODE;
import static com.antonstrokov.j_aide.api.util.TestConstants.FAST_MODE;
import static com.antonstrokov.j_aide.api.util.TestConstants.FIRST_LINE;
import static com.antonstrokov.j_aide.api.util.TestConstants.HIGH_CONFIDENCE;
import static com.antonstrokov.j_aide.api.util.TestConstants.HTTP_TEST_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.IDE_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.IMPROVE_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.IMPROVED_METHOD_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.api.util.TestConstants.METHOD_SYMBOL_KIND;
import static com.antonstrokov.j_aide.api.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.NO_RISK;
import static com.antonstrokov.j_aide.api.util.TestConstants.ORIGINAL_METHOD_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.PROJECT_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.RENAME_OPERATION;
import static com.antonstrokov.j_aide.api.util.TestConstants.STRUCTURAL_CONTEXT_END_LINE;
import static com.antonstrokov.j_aide.api.util.TestConstants.STRUCTURAL_CONTEXT_START_LINE;
import static com.antonstrokov.j_aide.api.util.TestConstants.TEST_GENERATION_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.TRACE_ID_KEY;
import static org.mockito.Mockito.when;

public final class TestSupport {

    private static final String ADD_METHOD_CODE = "public int add(int a, int b) { return a + b; }";
    private static final String STRUCTURAL_CONTEXT_FILE_NAME = "StructuralContextSmoke.java";
    private static final String GENERATION_SUMMARY = "Generated tests";
    private static final String GENERATED_TEST_CODE = "class StructuralContextSmokeTest {}";
    private static final String TEST_FRAMEWORK = "JUnit 5";
    private static final String COVERED_SCENARIO = "addition";
    private static final String IMPROVE_SUMMARY = "Improved method name";
    private static final String CHANGE_DESCRIPTION = "Метод main переименован в executeProgram";
    private static final String LOW_RISK = "low";
    private static final String NO_STRUCTURAL_CHANGES_SUMMARY = "No structural changes";
    private static final String IMPROVED_CODE = """
                class Example {
                        void executeProgram() {
                        }
                }
                """;

    private TestSupport() {
    }

    public static AiController createAiController(AiService aiService, String version) {
        return new AiController(aiService, new AppProperties(APP_NAME, version));
    }

    public static MockMvc createAiMockMvc(AiService aiService) {
        return MockMvcBuilders.standaloneSetup(createAiController(aiService, HTTP_TEST_VERSION))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    public static TestGenerationRequest createTestGenerationRequest(String structuralContext) {
        final TestGenerationRequest request = new TestGenerationRequest();
        request.setCode(ADD_METHOD_CODE);
        request.setStructuralContext(structuralContext);
        request.setSurroundingContext("");
        request.setMode(FAST_MODE);
        request.setLanguage(JAVA_LANGUAGE);
        request.setFileName(STRUCTURAL_CONTEXT_FILE_NAME);
        request.setLineStart(STRUCTURAL_CONTEXT_START_LINE);
        request.setLineEnd(STRUCTURAL_CONTEXT_END_LINE);
        request.setProjectName(PROJECT_NAME);
        request.setModuleName(MODULE_NAME);
        request.setPluginVersion(TEST_GENERATION_VERSION);
        request.setIdeVersion(IDE_VERSION);
        return request;
    }

    public static AiTestGenerationResult createTestGenerationResult() {
        final StructuredTestGenerationResponse response = new StructuredTestGenerationResponse();
        response.setSummary(GENERATION_SUMMARY);
        response.setTestCode(GENERATED_TEST_CODE);
        response.setTestFramework(TEST_FRAMEWORK);
        response.setCoveredScenarios(List.of(COVERED_SCENARIO));
        response.setRiskHint(NO_RISK);
        response.setConfidence(HIGH_CONFIDENCE);
        return new AiTestGenerationResult(response, null, FAST_MODE, JAVA_LANGUAGE, false);
    }

    public static ImproveRequest createImproveRequest(String code, int lineEnd) {
        final ImproveRequest request = new ImproveRequest();
        request.setCode(code);
        request.setMode(FAST_MODE);
        request.setLanguage(JAVA_LANGUAGE);
        request.setFileName(JAVA_FILE_NAME);
        request.setLineStart(FIRST_LINE);
        request.setLineEnd(lineEnd);
        request.setProjectName(PROJECT_NAME);
        request.setModuleName(MODULE_NAME);
        request.setPluginVersion(IMPROVE_VERSION);
        request.setIdeVersion(IDE_VERSION);
        return request;
    }

    public static AiImproveResult createImproveResultWithChangeFacts() {
        final StructuredImproveResponse response = new StructuredImproveResponse();
        response.setSummary(IMPROVE_SUMMARY);
        response.setImprovedCode(IMPROVED_CODE);
        response.setChanges(List.of(CHANGE_DESCRIPTION));
        response.setChangeFacts(List.of(createRenameChangeFact()));
        response.setRiskHint(LOW_RISK);
        response.setConfidence(HIGH_CONFIDENCE);
        return wrapImproveResult(response);
    }

    public static AiImproveResult createImproveResultWithoutChangeFacts() {
        final StructuredImproveResponse response = new StructuredImproveResponse();
        response.setSummary(NO_STRUCTURAL_CHANGES_SUMMARY);
        response.setImprovedCode(EXAMPLE_CODE);
        response.setChanges(List.of());
        response.setRiskHint(NO_RISK);
        response.setConfidence(HIGH_CONFIDENCE);
        return wrapImproveResult(response);
    }

    public static void stubImprove(AiService aiService, ImproveRequest request, AiImproveResult result) {
        when(aiService.improve(
                request.getCode(),
                request.getMode(),
                request.getLanguage(),
                request.getFileName(),
                request.getLineStart(),
                request.getLineEnd(),
                request.getProjectName(),
                request.getModuleName(),
                request.getPluginVersion(),
                request.getIdeVersion()
        )).thenReturn(result);
    }

    private static StructuredImproveChangeFact createRenameChangeFact() {
        final StructuredImproveChangeFact changeFact = new StructuredImproveChangeFact();
        changeFact.setOperation(RENAME_OPERATION);
        changeFact.setSymbolKind(METHOD_SYMBOL_KIND);
        changeFact.setBefore(ORIGINAL_METHOD_NAME);
        changeFact.setAfter(IMPROVED_METHOD_NAME);
        return changeFact;
    }

    private static AiImproveResult wrapImproveResult(StructuredImproveResponse response) {
        return new AiImproveResult(response, null, FAST_MODE, JAVA_LANGUAGE, false);
    }

    public static ExplainRequest createExplainRequest() {
        final ExplainRequest request = new ExplainRequest();
        request.setCode(EXAMPLE_CODE);
        request.setMode(FAST_MODE);
        request.setLanguage(JAVA_LANGUAGE);
        request.setFileName(JAVA_FILE_NAME);
        request.setLineStart(FIRST_LINE);
        request.setLineEnd(FIRST_LINE);
        request.setProjectName(PROJECT_NAME);
        request.setModuleName(MODULE_NAME);
        request.setPluginVersion(HTTP_TEST_VERSION);
        request.setIdeVersion(IDE_VERSION);
        return request;
    }

    public static ErrorExplainRequest createErrorExplainRequest(String errorText) {
        final ErrorExplainRequest request = new ErrorExplainRequest();
        request.setErrorText(errorText);
        request.setMode(FAST_MODE);
        request.setLanguage(JAVA_LANGUAGE);
        request.setFileName(JAVA_FILE_NAME);
        request.setLineStart(FIRST_LINE);
        request.setLineEnd(FIRST_LINE);
        request.setProjectName(PROJECT_NAME);
        request.setModuleName(MODULE_NAME);
        request.setPluginVersion(HTTP_TEST_VERSION);
        request.setIdeVersion(IDE_VERSION);
        return request;
    }

    public static void stubExplain(AiService aiService, ExplainRequest request, AiExplainResult result) {
        when(aiService.explain(
                request.getCode(), request.getMode(), request.getLanguage(), request.getFileName(),
                request.getLineStart(), request.getLineEnd(), request.getProjectName(), request.getModuleName(),
                request.getPluginVersion(), request.getIdeVersion()
        )).thenReturn(result);
    }

    public static void stubErrorExplain(AiService aiService, ErrorExplainRequest request, AiErrorExplainResult result) {
        when(aiService.explainError(
                request.getErrorText(), request.getMode(), request.getLanguage(), request.getFileName(),
                request.getLineStart(), request.getLineEnd(), request.getProjectName(), request.getModuleName(),
                request.getPluginVersion(), request.getIdeVersion()
        )).thenReturn(result);
    }

    public static <T> T withTraceId(String traceId, Supplier<T> action) {
        final String previousTraceId = MDC.get(TRACE_ID_KEY);
        MDC.put(TRACE_ID_KEY, traceId);
        try {
            return action.get();
        } finally {
            if (previousTraceId == null) {
                MDC.remove(TRACE_ID_KEY);
            } else {
                MDC.put(TRACE_ID_KEY, previousTraceId);
            }
        }
    }
}
