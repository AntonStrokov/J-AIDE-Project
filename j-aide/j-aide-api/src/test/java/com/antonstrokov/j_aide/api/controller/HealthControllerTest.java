package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.backend.BackendHealthStatus;
import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.config.AppProperties;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthDiagnosticCode;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthResult;
import com.antonstrokov.j_aide.core.dto.health.AiProviderHealthStatus;
import com.antonstrokov.j_aide.core.service.AiProviderHealthService;
import com.antonstrokov.j_aide.core.service.HealthService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class HealthControllerTest {

    private static final String MODEL = "jaide-test-model:custom";
    private static final String MESSAGE = "Configured model is unavailable.";

    private static final String PROVIDER_VERSION = "test-version";
    private static final String AI_HEALTH_ENDPOINT = "/ai/health";
    private static final String BACKEND_INFO_ENDPOINT = "/backend-info";
    private static final String DIAGNOSTICS_PARAM = "diagnostics";
    private static final String DIAGNOSTICS_ENABLED = "true";
    private static final String READY_STATUS = "READY";
    private static final String FAILED_STATUS = "FAILED";
    private static final String MODEL_NOT_FOUND_STATUS = "MODEL_NOT_FOUND";
    private static final int DIAGNOSTIC_FIELD_COUNT = 8;
    private static final int LEGACY_FIELD_COUNT = 6;
    private static final long RESPONSE_TIME_MS = 12L;
    private static final String OLLAMA_BASE_URL = "http://127.0.0.1:11434";
    private static final double OLLAMA_TEMPERATURE = 0.1;
    private static final long OLLAMA_TIMEOUT_SECONDS = 60L;
    private static final int CODE_LENGTH_LIMIT = 2000;
    private static final int ERROR_LENGTH_LIMIT = 15000;
    private static final int STRUCTURAL_CONTEXT_LENGTH_LIMIT = 2000;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private AiProviderHealthService aiProviderHealthService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        aiProviderHealthService = mock(AiProviderHealthService.class);

        final AiProviderHealthResult result = new AiProviderHealthResult(
                AiProviderHealthStatus.READY,
                AiProviderHealthStatus.READY,
                AiProviderHealthStatus.FAILED,
                PROVIDER_VERSION,
                RESPONSE_TIME_MS,
                MESSAGE,
                AiProviderHealthDiagnosticCode.MODEL_NOT_FOUND,
                MODEL
        );

        when(aiProviderHealthService.getHealthInfo()).thenReturn(result);
        when(aiProviderHealthService.getSetupHealthInfo()).thenReturn(result);

        final AiProperties properties = new AiProperties(
                new AiProperties.Ollama(
                        OLLAMA_BASE_URL,
                        MODEL,
                        OLLAMA_TEMPERATURE,
                        OLLAMA_TIMEOUT_SECONDS
                ),
                new AiProperties.Limits(CODE_LENGTH_LIMIT, ERROR_LENGTH_LIMIT, STRUCTURAL_CONTEXT_LENGTH_LIMIT)
        );

        final HealthController controller = new HealthController(
                mock(HealthService.class),
                mock(AppProperties.class),
                properties,
                aiProviderHealthService
        );

        mockMvc = standaloneSetup(controller).build();
    }

    @Test
    void shouldKeepLegacyAiHealthResponseByDefault() throws Exception {
        final String json = mockMvc.perform(get(AI_HEALTH_ENDPOINT))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertLegacyHealthResponse(json);

        verify(aiProviderHealthService).getSetupHealthInfo();
        verify(aiProviderHealthService, never()).getHealthInfo();
    }

    @Test
    void shouldIncludeDiagnosticsWhenExplicitlyRequested() throws Exception {
        final String json = mockMvc.perform(
                        get(AI_HEALTH_ENDPOINT).param(DIAGNOSTICS_PARAM, DIAGNOSTICS_ENABLED)
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        final JsonNode response = objectMapper.readTree(json);

        assertEquals(DIAGNOSTIC_FIELD_COUNT, response.size());
        assertEquals(READY_STATUS, response.path("backendStatus").asText());
        assertEquals(READY_STATUS, response.path("providerStatus").asText());
        assertEquals(FAILED_STATUS, response.path("modelStatus").asText());
        assertEquals(
                MODEL_NOT_FOUND_STATUS,
                response.path("diagnosticCode").asText()
        );
        assertEquals(MODEL, response.path("configuredModel").asText());

        verify(aiProviderHealthService).getSetupHealthInfo();
    }

    @Test
    void shouldKeepLegacyHealthFieldsInBackendInfo() throws Exception {
        final String json = mockMvc.perform(get(BACKEND_INFO_ENDPOINT))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        final JsonNode health = objectMapper.readTree(json).path("health");

        assertLegacyHealthResponse(health.toString());

        verify(aiProviderHealthService).getHealthInfo();
        verify(aiProviderHealthService, never()).getSetupHealthInfo();
    }

    private void assertLegacyHealthResponse(String json)
            throws JsonProcessingException {
        assertEquals(LEGACY_FIELD_COUNT, objectMapper.readTree(json).size());

        final LegacyHealthResponse expected = new LegacyHealthResponse(
                BackendHealthStatus.READY,
                BackendHealthStatus.READY,
                BackendHealthStatus.FAILED,
                PROVIDER_VERSION,
                RESPONSE_TIME_MS,
                MESSAGE
        );

        assertEquals(
                expected,
                objectMapper.readValue(json, LegacyHealthResponse.class)
        );
    }

    private record LegacyHealthResponse(
            BackendHealthStatus backendStatus,
            BackendHealthStatus providerStatus,
            BackendHealthStatus modelStatus,
            String providerVersion,
            Long responseTimeMs,
            String message
    ) {
    }
}
