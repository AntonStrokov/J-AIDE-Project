package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.backend.BackendCapabilities;
import com.antonstrokov.j_aide.api.dto.backend.BackendDefaults;
import com.antonstrokov.j_aide.api.dto.backend.BackendEndpoints;
import com.antonstrokov.j_aide.api.dto.backend.BackendHealthInfo;
import com.antonstrokov.j_aide.api.dto.backend.BackendHealthStatus;
import com.antonstrokov.j_aide.api.dto.backend.BackendInfoResponse;
import com.antonstrokov.j_aide.api.dto.backend.BackendLlmInfo;
import com.antonstrokov.j_aide.api.dto.backend.BackendMetadata;
import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.config.AppProperties;
import com.antonstrokov.j_aide.core.dto.common.ExplainMode;
import com.antonstrokov.j_aide.core.dto.common.SupportedFeature;
import com.antonstrokov.j_aide.core.dto.common.SupportedLanguage;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthResult;
import com.antonstrokov.j_aide.core.service.AiProviderHealthService;
import com.antonstrokov.j_aide.core.service.HealthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

import static com.antonstrokov.j_aide.api.util.Constants.AI_HEALTH_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.BACKEND_INFO_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.BACKEND_STATUS_UP;
import static com.antonstrokov.j_aide.api.util.Constants.DEFAULT_DIAGNOSTICS;
import static com.antonstrokov.j_aide.api.util.Constants.DIAGNOSTICS_PARAM;
import static com.antonstrokov.j_aide.api.util.Constants.EXPLAIN_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.EXPLAIN_STATUS_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.IMPROVE_ENDPOINT;
import static com.antonstrokov.j_aide.api.util.Constants.OLLAMA_PROVIDER;
import static com.antonstrokov.j_aide.api.util.Constants.PING_ENDPOINT;

@RestController
public class HealthController {

    private final HealthService healthService;
    private final AppProperties appProperties;
    private final AiProperties aiProperties;
    private final AiProviderHealthService aiProviderHealthService;

    public HealthController(
            HealthService healthService,
            AppProperties appProperties,
            AiProperties aiProperties,
            AiProviderHealthService aiProviderHealthService
    ) {
        this.healthService = healthService;
        this.appProperties = appProperties;
        this.aiProperties = aiProperties;
        this.aiProviderHealthService = aiProviderHealthService;
    }

    @GetMapping(PING_ENDPOINT)
    public String ping() {
        return healthService.getStatus();
    }

    @GetMapping(EXPLAIN_STATUS_ENDPOINT)
    public String explain() {
        return healthService.explainStatus();
    }

    @GetMapping(BACKEND_INFO_ENDPOINT)
    public BackendInfoResponse backendInfo() {
        final BackendInfoResponse response = new BackendInfoResponse();

        final BackendMetadata metadata = buildBackendMetadata();
        response.setMetadata(metadata);

        final BackendDefaults defaults = buildBackendDefaults();
        response.setDefaults(defaults);

        final BackendLlmInfo llmInfo = buildBackendLlmInfo();
        response.setLlmInfo(llmInfo);

        final BackendEndpoints endpoints = buildBackendEndpoints();
        response.setEndpoints(endpoints);

        final BackendCapabilities capabilities = buildBackendCapabilities();
        response.setCapabilities(capabilities);

        final AiProviderHealthResult healthResult =
                aiProviderHealthService.getHealthInfo();

        final BackendHealthInfo health = buildBackendHealthInfo(healthResult, false);
        response.setHealth(health);

        return response;
    }

    @GetMapping(AI_HEALTH_ENDPOINT)
    public BackendHealthInfo aiHealth(
            @RequestParam(name = DIAGNOSTICS_PARAM, defaultValue = DEFAULT_DIAGNOSTICS)
            boolean includeDiagnostics
    ) {
        final AiProviderHealthResult healthResult =
                aiProviderHealthService.getSetupHealthInfo();

        return buildBackendHealthInfo(healthResult, includeDiagnostics);
    }

    private BackendMetadata buildBackendMetadata() {
        final BackendMetadata metadata = new BackendMetadata();
        metadata.setBackendName(appProperties.name());
        metadata.setBackendVersion(appProperties.version());
        metadata.setStatus(BACKEND_STATUS_UP);

        return metadata;
    }

    private BackendDefaults buildBackendDefaults() {
        final BackendDefaults defaults = new BackendDefaults();
        defaults.setDefaultMode(ExplainMode.SMART.name());
        defaults.setDefaultLanguage(SupportedLanguage.JAVA.name());

        return defaults;
    }

    private BackendLlmInfo buildBackendLlmInfo() {
        final BackendLlmInfo llmInfo = new BackendLlmInfo();
        llmInfo.setLlmProvider(OLLAMA_PROVIDER);
        llmInfo.setLlmModel(aiProperties.ollama().model());

        return llmInfo;
    }

    private BackendEndpoints buildBackendEndpoints() {
        final BackendEndpoints endpoints = new BackendEndpoints();
        endpoints.setExplainEndpoint(EXPLAIN_ENDPOINT);
        endpoints.setImproveEndpoint(IMPROVE_ENDPOINT);

        return endpoints;
    }

    private BackendCapabilities buildBackendCapabilities() {
        final BackendCapabilities capabilities = new BackendCapabilities();

        capabilities.setSupportedModes(Arrays.stream(ExplainMode.values())
                .map(Enum::name)
                .toList());

        capabilities.setSupportedLanguages(Arrays.stream(SupportedLanguage.values())
                .map(Enum::name)
                .toList());

        capabilities.setSupportedFeatures(Arrays.stream(SupportedFeature.values())
                .map(Enum::name)
                .toList());

        return capabilities;
    }

    private BackendHealthInfo buildBackendHealthInfo(
            AiProviderHealthResult healthResult,
            boolean includeDiagnostics
    ) {
        final BackendHealthInfo health = new BackendHealthInfo();

        health.setBackendStatus(
                BackendHealthStatus.valueOf(healthResult.backendStatus().name())
        );
        health.setProviderStatus(
                BackendHealthStatus.valueOf(healthResult.providerStatus().name())
        );
        health.setModelStatus(
                BackendHealthStatus.valueOf(healthResult.modelStatus().name())
        );
        health.setProviderVersion(healthResult.providerVersion());
        health.setResponseTimeMs(healthResult.responseTimeMs());
        health.setMessage(healthResult.message());

        if (includeDiagnostics) {
            health.setDiagnosticCode(healthResult.diagnosticCode().name());
            health.setConfiguredModel(healthResult.configuredModel());
        }

        return health;
    }
}
