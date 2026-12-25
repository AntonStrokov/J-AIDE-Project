package com.antonstrokov.j_aide.api.mapper;

import com.antonstrokov.j_aide.api.dto.error.ErrorExplainMetadata;
import com.antonstrokov.j_aide.api.dto.error.ErrorExplainResponse;
import com.antonstrokov.j_aide.api.dto.error.ErrorExplanation;
import com.antonstrokov.j_aide.api.dto.explain.ExplainEffectiveContext;
import com.antonstrokov.j_aide.api.dto.explain.ExplainFileContext;
import com.antonstrokov.j_aide.api.dto.explain.ExplainMetadata;
import com.antonstrokov.j_aide.api.dto.explain.ExplainRequest;
import com.antonstrokov.j_aide.api.dto.explain.ExplainRequestContext;
import com.antonstrokov.j_aide.api.dto.explain.ExplainResponse;
import com.antonstrokov.j_aide.api.dto.improve.ImproveChangeFact;
import com.antonstrokov.j_aide.api.dto.improve.ImproveMetadata;
import com.antonstrokov.j_aide.api.dto.improve.ImproveResponse;
import com.antonstrokov.j_aide.api.dto.improve.ImproveResult;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationMetadata;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationResponse;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationResult;
import com.antonstrokov.j_aide.core.dto.error.AiErrorExplainResult;
import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveChangeFact;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveResponse;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;

import static com.antonstrokov.j_aide.api.util.Constants.LINE_RANGE_TEMPLATE;
import static com.antonstrokov.j_aide.api.util.Constants.PLAIN_TEXT_LANGUAGE;

public final class AiResponseMapper {

    private AiResponseMapper() {
    }

    public static ExplainResponse mapExplain(
            ExplainRequest request,
            AiExplainResult result,
            String traceId,
            String backendVersion,
            long responseTimeMs,
            boolean success
    ) {
        final ExplainResponse response = new ExplainResponse();
        response.setExplanation(result.getExplanation());
        response.setRawJson(result.getRawJson());
        response.setSuccess(success);
        response.setMetadata(buildExplainMetadata(traceId, backendVersion, responseTimeMs, result.getRetried()));
        response.setEffectiveContext(buildEffectiveContext(result));
        response.setFileContext(buildFileContext(request));
        response.setRequestContext(buildRequestContext(request));
        return response;
    }

    public static ImproveResponse mapImprove(
            AiImproveResult result,
            String traceId,
            String backendVersion,
            long responseTimeMs,
            boolean success
    ) {
        final ImproveResult improvement = mapImprovement(result.getImprovement());

        final ImproveMetadata metadata = new ImproveMetadata();
        metadata.setTraceId(traceId);
        metadata.setBackendVersion(backendVersion);
        metadata.setResponseTimeMs(responseTimeMs);
        metadata.setRetried(result.getRetried());

        final ImproveResponse response = new ImproveResponse();
        response.setImprovement(improvement);
        response.setRawJson(result.getRawJson());
        response.setSuccess(success);
        response.setMetadata(metadata);
        return response;
    }

    public static TestGenerationResponse mapTestGeneration(
            AiTestGenerationResult result,
            String traceId,
            String backendVersion,
            long responseTimeMs,
            boolean success
    ) {
        final var source = result.getTestResult();
        final TestGenerationResult testResult = new TestGenerationResult();
        testResult.setSummary(source.getSummary());
        testResult.setTestCode(source.getTestCode());
        testResult.setTestFramework(source.getTestFramework());
        testResult.setCoveredScenarios(source.getCoveredScenarios());
        testResult.setRiskHint(source.getRiskHint());
        testResult.setConfidence(source.getConfidence());

        final TestGenerationMetadata metadata = new TestGenerationMetadata();
        metadata.setTraceId(traceId);
        metadata.setBackendVersion(backendVersion);
        metadata.setResponseTimeMs(responseTimeMs);
        metadata.setRetried(result.getRetried());

        final TestGenerationResponse response = new TestGenerationResponse();
        response.setTestResult(testResult);
        response.setRawJson(result.getRawJson());
        response.setSuccess(success);
        response.setMetadata(metadata);
        return response;
    }

    public static ErrorExplainResponse mapErrorExplain(
            AiErrorExplainResult result,
            String traceId,
            String backendVersion,
            long responseTimeMs,
            boolean success
    ) {
        final var source = result.getErrorExplanation();
        final ErrorExplanation errorExplanation = new ErrorExplanation();
        errorExplanation.setSummary(source.getSummary());
        errorExplanation.setLikelyCause(source.getLikelyCause());
        errorExplanation.setWhereToLook(source.getWhereToLook());
        errorExplanation.setSuggestedFixes(source.getSuggestedFixes());
        errorExplanation.setRiskHint(source.getRiskHint());
        errorExplanation.setConfidence(source.getConfidence());

        final ErrorExplainMetadata metadata = new ErrorExplainMetadata();
        metadata.setTraceId(traceId);
        metadata.setBackendVersion(backendVersion);
        metadata.setResponseTimeMs(responseTimeMs);
        metadata.setRetried(result.getRetried());

        final ErrorExplainResponse response = new ErrorExplainResponse();
        response.setErrorExplanation(errorExplanation);
        response.setRawJson(result.getRawJson());
        response.setSuccess(success);
        response.setMetadata(metadata);
        return response;
    }

    private static ImproveResult mapImprovement(StructuredImproveResponse source) {
        final ImproveResult improvement = new ImproveResult();
        improvement.setSummary(source.getSummary());
        improvement.setImprovedCode(source.getImprovedCode());
        improvement.setChanges(source.getChanges());

        if (source.getChangeFacts() != null) {
            improvement.setChangeFacts(source.getChangeFacts().stream()
                    .map(AiResponseMapper::mapChangeFact)
                    .toList());
        }

        improvement.setRiskHint(source.getRiskHint());
        improvement.setConfidence(source.getConfidence());
        return improvement;
    }

    private static ImproveChangeFact mapChangeFact(StructuredImproveChangeFact source) {
        final ImproveChangeFact mapped = new ImproveChangeFact();
        mapped.setOperation(source.getOperation());
        mapped.setSymbolKind(source.getSymbolKind());
        mapped.setBefore(source.getBefore());
        mapped.setAfter(source.getAfter());
        return mapped;
    }

    private static ExplainMetadata buildExplainMetadata(
            String traceId,
            String backendVersion,
            long responseTimeMs,
            Boolean retried
    ) {
        final ExplainMetadata metadata = new ExplainMetadata();
        metadata.setTraceId(traceId);
        metadata.setBackendVersion(backendVersion);
        metadata.setResponseTimeMs(responseTimeMs);
        metadata.setRetried(retried);
        return metadata;
    }

    private static ExplainEffectiveContext buildEffectiveContext(AiExplainResult result) {
        final ExplainEffectiveContext effectiveContext = new ExplainEffectiveContext();
        effectiveContext.setMode(result.getMode());
        effectiveContext.setLanguage(result.getLanguage());
        effectiveContext.setSupportedLanguage(!PLAIN_TEXT_LANGUAGE.equals(result.getLanguage()));
        return effectiveContext;
    }

    private static ExplainFileContext buildFileContext(ExplainRequest request) {
        final ExplainFileContext fileContext = new ExplainFileContext();
        fileContext.setFileName(request.getFileName());
        fileContext.setLineRange(buildLineRange(request));
        fileContext.setProjectName(request.getProjectName());
        fileContext.setModuleName(request.getModuleName());
        return fileContext;
    }

    private static String buildLineRange(ExplainRequest request) {
        return request.getLineStart() != null && request.getLineEnd() != null ?
                LINE_RANGE_TEMPLATE.formatted(request.getLineStart(), request.getLineEnd()) :
                null;
    }

    private static ExplainRequestContext buildRequestContext(ExplainRequest request) {
        final ExplainRequestContext requestContext = new ExplainRequestContext();
        requestContext.setRequestLanguage(request.getLanguage());
        requestContext.setRequestMode(request.getMode());
        requestContext.setRequestFileName(request.getFileName());
        requestContext.setRequestProjectName(request.getProjectName());
        requestContext.setRequestModuleName(request.getModuleName());
        requestContext.setRequestPluginVersion(request.getPluginVersion());
        requestContext.setRequestIdeVersion(request.getIdeVersion());
        return requestContext;
    }
}
