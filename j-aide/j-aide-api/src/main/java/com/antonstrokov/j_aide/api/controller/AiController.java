package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.error.ErrorExplainRequest;
import com.antonstrokov.j_aide.api.dto.error.ErrorExplainResponse;
import com.antonstrokov.j_aide.api.dto.explain.ExplainRequest;
import com.antonstrokov.j_aide.api.dto.explain.ExplainResponse;
import com.antonstrokov.j_aide.api.dto.improve.ImproveRequest;
import com.antonstrokov.j_aide.api.dto.improve.ImproveResponse;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationRequest;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationResponse;
import com.antonstrokov.j_aide.core.config.AppProperties;
import com.antonstrokov.j_aide.core.dto.error.AiErrorExplainResult;
import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.antonstrokov.j_aide.core.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static com.antonstrokov.j_aide.api.mapper.AiResponseMapper.mapErrorExplain;
import static com.antonstrokov.j_aide.api.mapper.AiResponseMapper.mapExplain;
import static com.antonstrokov.j_aide.api.mapper.AiResponseMapper.mapImprove;
import static com.antonstrokov.j_aide.api.mapper.AiResponseMapper.mapTestGeneration;
import static com.antonstrokov.j_aide.api.util.Constants.EMPTY_CODE_MESSAGE;
import static com.antonstrokov.j_aide.api.util.Constants.EMPTY_ERROR_MESSAGE;
import static com.antonstrokov.j_aide.api.util.Constants.ERROR_EXPLAIN_CONTEXT_OPERATION;
import static com.antonstrokov.j_aide.api.util.Constants.ERROR_EXPLAIN_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.ERROR_EXPLAIN_RESULT_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.EXPLAIN_CONTEXT_OPERATION;
import static com.antonstrokov.j_aide.api.util.Constants.EXPLAIN_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.EXPLAIN_RESULT_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.IMPROVE_CONTEXT_OPERATION;
import static com.antonstrokov.j_aide.api.util.Constants.IMPROVE_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.IMPROVE_RESULT_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.RECEIVED_ERROR_EXPLAIN_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.RECEIVED_EXPLAIN_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.RECEIVED_IMPROVE_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.RECEIVED_TEST_GENERATION_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.REQUEST_CONTEXT_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.REQUEST_METADATA_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.TEST_GENERATION_CONTEXT_OPERATION;
import static com.antonstrokov.j_aide.api.util.Constants.TEST_GENERATION_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.TEST_GENERATION_RESULT_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.TRACE_ID_KEY;

@RestController
public class AiController {

    private static final Logger LOG = LoggerFactory.getLogger(AiController.class);

    private final AiService aiService;
    private final AppProperties appProperties;

    public AiController(AiService aiService, AppProperties appProperties) {
        this.aiService = aiService;
        this.appProperties = appProperties;
    }

    @PostMapping(EXPLAIN_ENDPOINT)
    public ExplainResponse explain(@RequestBody ExplainRequest request) {
        final long startTime = System.currentTimeMillis();
        final String code = requireNonNullText(request.getCode(), EMPTY_CODE_MESSAGE);

        LOG.info(RECEIVED_EXPLAIN_LOG, code.length());
        logExplainContext(request);

        final AiExplainResult result = aiService.explain(
                code,
                request.getMode(),
                request.getLanguage(),
                request.getFileName(),
                request.getLineStart(),
                request.getLineEnd(),
                request.getProjectName(),
                request.getModuleName(),
                request.getPluginVersion(),
                request.getIdeVersion()
        );

        final long responseTimeMs = calculateResponseTimeMs(startTime);
        final String traceId = getTraceId();
        final boolean success = result.getRawJson() == null;
        logExplainResult(result, success, responseTimeMs);

        return mapExplain(request, result, traceId, getBackendVersion(), responseTimeMs, success);
    }

    @PostMapping(IMPROVE_ENDPOINT)
    public ImproveResponse improve(@RequestBody ImproveRequest request) {
        final long startTime = System.currentTimeMillis();
        final String code = requireNonNullText(request.getCode(), EMPTY_CODE_MESSAGE);

        LOG.info(RECEIVED_IMPROVE_LOG, code.length());
        logImproveContext(request);

        final AiImproveResult result = aiService.improve(
                code,
                request.getMode(),
                request.getLanguage(),
                request.getFileName(),
                request.getLineStart(),
                request.getLineEnd(),
                request.getProjectName(),
                request.getModuleName(),
                request.getPluginVersion(),
                request.getIdeVersion()
        );

        final long responseTimeMs = calculateResponseTimeMs(startTime);
        final boolean success = result.getRawJson() == null;
        logImproveResult(result, success, responseTimeMs);

        return mapImprove(result, getTraceId(), getBackendVersion(), responseTimeMs, success);
    }

    @PostMapping(TEST_GENERATION_ENDPOINT)
    public TestGenerationResponse generateTests(@RequestBody TestGenerationRequest request) {
        final long startTime = System.currentTimeMillis();
        final String code = requireNonNullText(request.getCode(), EMPTY_CODE_MESSAGE);

        LOG.info(RECEIVED_TEST_GENERATION_LOG, code.length());
        logTestGenerationContext(request);

        final AiTestGenerationResult result = aiService.generateTests(
                code,
                request.getStructuralContext(),
                request.getMode(),
                request.getLanguage(),
                request.getFileName(),
                request.getLineStart(),
                request.getLineEnd(),
                request.getProjectName(),
                request.getModuleName(),
                request.getPluginVersion(),
                request.getIdeVersion()
        );

        final long responseTimeMs = calculateResponseTimeMs(startTime);
        final boolean success = result.getRawJson() == null;
        logTestGenerationResult(result, success, responseTimeMs);

        return mapTestGeneration(result, getTraceId(), getBackendVersion(), responseTimeMs, success);
    }

    @PostMapping(ERROR_EXPLAIN_ENDPOINT)
    public ErrorExplainResponse explainError(@RequestBody ErrorExplainRequest request) {
        final long startTime = System.currentTimeMillis();
        final String errorText = requireNonNullText(request.getErrorText(), EMPTY_ERROR_MESSAGE);

        LOG.info(RECEIVED_ERROR_EXPLAIN_LOG, errorText.length());
        logErrorExplainContext(request);

        final AiErrorExplainResult result = aiService.explainError(
                errorText,
                request.getMode(),
                request.getLanguage(),
                request.getFileName(),
                request.getLineStart(),
                request.getLineEnd(),
                request.getProjectName(),
                request.getModuleName(),
                request.getPluginVersion(),
                request.getIdeVersion()
        );

        final long responseTimeMs = calculateResponseTimeMs(startTime);
        final boolean success = result.getRawJson() == null;
        logErrorExplainResult(result, success, responseTimeMs);

        return mapErrorExplain(result, getTraceId(), getBackendVersion(), responseTimeMs, success);
    }

    private String getBackendVersion() {
        return appProperties.version();
    }

    private String getTraceId() {
        return MDC.get(TRACE_ID_KEY);
    }

    private void logExplainContext(ExplainRequest request) {
        LOG.info(
                REQUEST_CONTEXT_LOG.formatted(EXPLAIN_CONTEXT_OPERATION, REQUEST_METADATA_LOG),
                request.getLanguage(), request.getMode(), request.getFileName(),
                request.getLineStart(), request.getLineEnd(), request.getProjectName(),
                request.getModuleName(), request.getPluginVersion(), request.getIdeVersion()
        );
    }

    private void logImproveContext(ImproveRequest request) {
        LOG.info(
                REQUEST_CONTEXT_LOG.formatted(IMPROVE_CONTEXT_OPERATION, REQUEST_METADATA_LOG),
                request.getLanguage(), request.getMode(), request.getFileName(),
                request.getLineStart(), request.getLineEnd(), request.getProjectName(),
                request.getModuleName(), request.getPluginVersion(), request.getIdeVersion()
        );
    }

    private void logTestGenerationContext(TestGenerationRequest request) {
        LOG.info(
                REQUEST_CONTEXT_LOG.formatted(TEST_GENERATION_CONTEXT_OPERATION, REQUEST_METADATA_LOG),
                request.getLanguage(), request.getMode(), request.getFileName(),
                request.getLineStart(), request.getLineEnd(), request.getProjectName(),
                request.getModuleName(), request.getPluginVersion(), request.getIdeVersion()
        );
    }

    private void logErrorExplainContext(ErrorExplainRequest request) {
        LOG.info(
                REQUEST_CONTEXT_LOG.formatted(ERROR_EXPLAIN_CONTEXT_OPERATION, REQUEST_METADATA_LOG),
                request.getLanguage(), request.getMode(), request.getFileName(),
                request.getLineStart(), request.getLineEnd(), request.getProjectName(),
                request.getModuleName(), request.getPluginVersion(), request.getIdeVersion()
        );
    }

    private void logExplainResult(AiExplainResult result, boolean success, long responseTimeMs) {
        LOG.info(EXPLAIN_RESULT_LOG, result.getExplanation().getComplexity(),
                result.getExplanation().getConfidence(), success, responseTimeMs);
    }

    private void logImproveResult(AiImproveResult result, boolean success, long responseTimeMs) {
        LOG.info(IMPROVE_RESULT_LOG, result.getImprovement().getConfidence(), success, responseTimeMs);
    }

    private void logTestGenerationResult(AiTestGenerationResult result, boolean success, long responseTimeMs) {
        LOG.info(TEST_GENERATION_RESULT_LOG, result.getTestResult().getTestFramework(),
                result.getTestResult().getConfidence(), success, responseTimeMs);
    }

    private void logErrorExplainResult(AiErrorExplainResult result, boolean success, long responseTimeMs) {
        LOG.info(ERROR_EXPLAIN_RESULT_LOG, result.getErrorExplanation().getConfidence(), success, responseTimeMs);
    }

    private long calculateResponseTimeMs(long startTime) {
        return System.currentTimeMillis() - startTime;
    }

    private static String requireNonNullText(String text, String errorMessage) {
        if (text == null) {
            throw new IllegalArgumentException(errorMessage);
        }
        return text;
    }
}
