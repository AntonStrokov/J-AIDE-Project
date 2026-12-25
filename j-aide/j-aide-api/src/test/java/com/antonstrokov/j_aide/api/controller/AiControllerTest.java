package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.improve.ImproveRequest;
import com.antonstrokov.j_aide.api.dto.improve.ImproveResponse;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationRequest;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.antonstrokov.j_aide.core.service.AiService;
import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.exception.TimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static com.antonstrokov.j_aide.api.util.TestConstants.EXAMPLE_CODE;
import static com.antonstrokov.j_aide.api.util.TestConstants.FIRST_LINE;
import static com.antonstrokov.j_aide.api.util.TestConstants.IMPROVE_METHOD_END_LINE;
import static com.antonstrokov.j_aide.api.util.TestConstants.IMPROVE_VERSION;
import static com.antonstrokov.j_aide.api.util.TestConstants.IMPROVED_METHOD_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.METHOD_SYMBOL_KIND;
import static com.antonstrokov.j_aide.api.util.TestConstants.ORIGINAL_METHOD_NAME;
import static com.antonstrokov.j_aide.api.util.TestConstants.RENAME_OPERATION;
import static com.antonstrokov.j_aide.api.util.TestConstants.TEST_GENERATION_VERSION;
import static com.antonstrokov.j_aide.api.util.TestSupport.createAiController;
import static com.antonstrokov.j_aide.api.util.TestSupport.createAiMockMvc;
import static com.antonstrokov.j_aide.api.util.TestSupport.createImproveRequest;
import static com.antonstrokov.j_aide.api.util.TestSupport.createImproveResultWithChangeFacts;
import static com.antonstrokov.j_aide.api.util.TestSupport.createImproveResultWithoutChangeFacts;
import static com.antonstrokov.j_aide.api.util.TestSupport.createTestGenerationRequest;
import static com.antonstrokov.j_aide.api.util.TestSupport.createTestGenerationResult;
import static com.antonstrokov.j_aide.api.util.TestSupport.stubImprove;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AiControllerTest {

    private static final int EXPECTED_CHANGE_FACT_COUNT = 1;
    private static final String EXPLAIN_ENDPOINT = "/ai/explain";
    private static final String NULL_FIELD_JSON_TEMPLATE = "{\"%s\":null}";
    private static final String EMPTY_JSON = "{}";
    private static final String MALFORMED_EXPLAIN_JSON = "{\"code\":";
    private static final String EXPLAIN_REQUEST_JSON = "{\"code\":\"int sum = 2 + 3;\"}";
    private static final String ERROR_JSON_PATH = "$.error";
    private static final String TEST_PROVIDER_FAILURE = "Test provider failure";
    private static final String TEST_PROVIDER_TIMEOUT = "Test provider timeout";
    private static final String BAD_GATEWAY_MESSAGE = "Ollama returned a server error. Please try again.";
    private static final String GATEWAY_TIMEOUT_MESSAGE = "Ollama did not respond in time. Please try again.";
    private static final String STRUCTURAL_CONTEXT = """
                package smoke
                class StructuralContextSmoke
                int add(int a, int b)
                """;
    private static final String IMPROVE_SOURCE_CODE = """
                class Example {
                        void main() {
                        }
                }
                """;

    @Test
    void shouldPassStructuralContextToAiService() {
        final AiService aiService = mock(AiService.class);
        final AiController controller = createAiController(aiService, TEST_GENERATION_VERSION);
        final TestGenerationRequest request = createTestGenerationRequest(STRUCTURAL_CONTEXT);
        final AiTestGenerationResult aiResult = createTestGenerationResult();

        when(aiService.generateTests(
                request.getCode(),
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
        )).thenReturn(aiResult);

        controller.generateTests(request);

        verify(aiService).generateTests(
                request.getCode(),
                STRUCTURAL_CONTEXT,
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
    }

    @Test
    void shouldMapStructuredImproveChangeFactsToApiResponse() {
        final AiService aiService = mock(AiService.class);
        final AiController controller = createAiController(aiService, IMPROVE_VERSION);
        final ImproveRequest request = createImproveRequest(IMPROVE_SOURCE_CODE, IMPROVE_METHOD_END_LINE);
        stubImprove(aiService, request, createImproveResultWithChangeFacts());

        final ImproveResponse response = controller.improve(request);

        assertNotNull(response.getImprovement());
        assertNotNull(response.getImprovement().getChangeFacts());
        assertEquals(EXPECTED_CHANGE_FACT_COUNT, response.getImprovement().getChangeFacts().size());
        final var changeFact = response.getImprovement().getChangeFacts().getFirst();
        assertEquals(RENAME_OPERATION, changeFact.getOperation());
        assertEquals(METHOD_SYMBOL_KIND, changeFact.getSymbolKind());
        assertEquals(ORIGINAL_METHOD_NAME, changeFact.getBefore());
        assertEquals(IMPROVED_METHOD_NAME, changeFact.getAfter());
    }

    @Test
    void shouldPreserveAbsentImproveChangeFacts() {
        final AiService aiService = mock(AiService.class);
        final AiController controller = createAiController(aiService, IMPROVE_VERSION);
        final ImproveRequest request = createImproveRequest(EXAMPLE_CODE, FIRST_LINE);
        stubImprove(aiService, request, createImproveResultWithoutChangeFacts());

        final ImproveResponse response = controller.improve(request);

        assertNotNull(response.getImprovement());
        assertNull(response.getImprovement().getChangeFacts());
    }

    @ParameterizedTest
    @CsvSource({
            "/ai/explain, code",
            "/ai/improve, code",
            "/ai/tests, code",
            "/ai/explain-error, errorText"
    })
    void shouldReturnBadRequestWhenRequiredTextIsNull(String endpoint, String field) throws Exception {
        final AiService aiService = mock(AiService.class);
        final MockMvc mockMvc = createAiMockMvc(aiService);

        mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(NULL_FIELD_JSON_TEMPLATE.formatted(field)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EMPTY_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadRequestWhenExplainJsonIsMalformed() throws Exception {
        final AiService aiService = mock(AiService.class);
        final MockMvc mockMvc = createAiMockMvc(aiService);

        mockMvc.perform(post(EXPLAIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MALFORMED_EXPLAIN_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadGatewayWhenOllamaReturnsServerError() throws Exception {
        final AiService aiService = mock(AiService.class, invocation -> {
            throw new InternalServerException(TEST_PROVIDER_FAILURE);
        });
        final MockMvc mockMvc = createAiMockMvc(aiService);

        mockMvc.perform(post(EXPLAIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EXPLAIN_REQUEST_JSON))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath(ERROR_JSON_PATH).value(BAD_GATEWAY_MESSAGE));
    }

    @Test
    void shouldReturnGatewayTimeoutWhenOllamaTimesOut() throws Exception {
        final AiService aiService = mock(AiService.class, invocation -> {
            throw new TimeoutException(TEST_PROVIDER_TIMEOUT);
        });
        final MockMvc mockMvc = createAiMockMvc(aiService);

        mockMvc.perform(post(EXPLAIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EXPLAIN_REQUEST_JSON))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath(ERROR_JSON_PATH).value(GATEWAY_TIMEOUT_MESSAGE));
    }
}
