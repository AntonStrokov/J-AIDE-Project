package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.backend.*;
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

    @GetMapping("/ping")
    public String ping() {
        return healthService.getStatus();
    }

    @GetMapping("/explain")
    public String explain() {
        return healthService.explainStatus();
    }

    @GetMapping("/backend-info")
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

    @GetMapping("/ai/health")
    public BackendHealthInfo aiHealth(
            @RequestParam(name = "diagnostics", defaultValue = "false")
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
        metadata.setStatus("UP");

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
        llmInfo.setLlmProvider("OLLAMA");
        llmInfo.setLlmModel(aiProperties.ollama().model());

        return llmInfo;
    }

    private BackendEndpoints buildBackendEndpoints() {
        final BackendEndpoints endpoints = new BackendEndpoints();
        endpoints.setExplainEndpoint("/ai/explain");
        endpoints.setImproveEndpoint("/ai/improve");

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
