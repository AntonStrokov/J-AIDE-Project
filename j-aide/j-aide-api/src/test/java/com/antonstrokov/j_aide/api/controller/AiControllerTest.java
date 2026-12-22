package com.antonstrokov.j_aide.api.controller;

import com.antonstrokov.j_aide.api.dto.improve.ImproveRequest;
import com.antonstrokov.j_aide.api.dto.improve.ImproveResponse;
import com.antonstrokov.j_aide.api.dto.tests.TestGenerationRequest;
import com.antonstrokov.j_aide.api.handler.GlobalExceptionHandler;
import com.antonstrokov.j_aide.core.config.AppProperties;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveChangeFact;
import com.antonstrokov.j_aide.core.dto.improve.StructuredImproveResponse;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.antonstrokov.j_aide.core.dto.tests.StructuredTestGenerationResponse;
import com.antonstrokov.j_aide.core.service.AiService;
import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.exception.TimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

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

    @Test
    void shouldPassStructuralContextToAiService() {
        final AiService aiService = mock(AiService.class);

        final AppProperties appProperties = new AppProperties(
                "j-aide",
                "0.1.1"
        );

        final AiController controller = new AiController(
                aiService,
                appProperties
        );

        final String structuralContext = """
                package smoke
                class StructuralContextSmoke
                int add(int a, int b)
                """;

        final TestGenerationRequest request = new TestGenerationRequest();
        request.setCode("public int add(int a, int b) { return a + b; }");
        request.setStructuralContext(structuralContext);
        request.setSurroundingContext("");
        request.setMode("FAST");
        request.setLanguage("java");
        request.setFileName("StructuralContextSmoke.java");
        request.setLineStart(5);
        request.setLineEnd(7);
        request.setProjectName("demo-project");
        request.setModuleName("demo-module");
        request.setPluginVersion("0.1.1");
        request.setIdeVersion("2025.1");

        final StructuredTestGenerationResponse structuredResponse =
                new StructuredTestGenerationResponse();

        structuredResponse.setSummary("Generated tests");
        structuredResponse.setTestCode("class StructuralContextSmokeTest {}");
        structuredResponse.setTestFramework("JUnit 5");
        structuredResponse.setCoveredScenarios(List.of("addition"));
        structuredResponse.setRiskHint("none");
        structuredResponse.setConfidence("high");

        final AiTestGenerationResult aiResult = new AiTestGenerationResult(
                structuredResponse,
                null,
                "FAST",
                "java",
                false
        );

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
                structuralContext,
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

        final AppProperties appProperties = new AppProperties(
                "j-aide",
                "0.1.2"
        );

        final AiController controller = new AiController(
                aiService,
                appProperties
        );

        final ImproveRequest request = new ImproveRequest();
        request.setCode("""
                class Example {
                        void main() {
                        }
                }
                """);
        request.setMode("FAST");
        request.setLanguage("java");
        request.setFileName("Example.java");
        request.setLineStart(1);
        request.setLineEnd(5);
        request.setProjectName("demo-project");
        request.setModuleName("demo-module");
        request.setPluginVersion("0.1.2");
        request.setIdeVersion("2025.1");

        final StructuredImproveChangeFact changeFact =
                new StructuredImproveChangeFact();
        changeFact.setOperation("rename");
        changeFact.setSymbolKind("method");
        changeFact.setBefore("main");
        changeFact.setAfter("executeProgram");

        final StructuredImproveResponse structuredResponse =
                new StructuredImproveResponse();
        structuredResponse.setSummary("Improved method name");
        structuredResponse.setImprovedCode("""
                class Example {
                        void executeProgram() {
                        }
                }
                """);
        structuredResponse.setChanges(
                List.of("Метод main переименован в executeProgram")
        );
        structuredResponse.setChangeFacts(List.of(changeFact));
        structuredResponse.setRiskHint("low");
        structuredResponse.setConfidence("high");

        final AiImproveResult aiResult = new AiImproveResult(
                structuredResponse,
                null,
                "FAST",
                "java",
                false
        );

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
        )).thenReturn(aiResult);

        final ImproveResponse response = controller.improve(request);

        assertNotNull(response.getImprovement());
        assertNotNull(response.getImprovement().getChangeFacts());
        assertEquals(
                1,
                response.getImprovement().getChangeFacts().size()
        );
        assertEquals(
                "rename",
                response.getImprovement()
                        .getChangeFacts()
                        .getFirst()
                        .getOperation()
        );
        assertEquals(
                "method",
                response.getImprovement()
                        .getChangeFacts()
                        .getFirst()
                        .getSymbolKind()
        );
        assertEquals(
                "main",
                response.getImprovement()
                        .getChangeFacts()
                        .getFirst()
                        .getBefore()
        );
        assertEquals(
                "executeProgram",
                response.getImprovement()
                        .getChangeFacts()
                        .getFirst()
                        .getAfter()
        );
    }

    @Test
    void shouldPreserveAbsentImproveChangeFacts() {
        final AiService aiService = mock(AiService.class);

        final AppProperties appProperties = new AppProperties(
                "j-aide",
                "0.1.2"
        );

        final AiController controller = new AiController(
                aiService,
                appProperties
        );

        final ImproveRequest request = new ImproveRequest();
        request.setCode("class Example {}");
        request.setMode("FAST");
        request.setLanguage("java");
        request.setFileName("Example.java");
        request.setLineStart(1);
        request.setLineEnd(1);
        request.setProjectName("demo-project");
        request.setModuleName("demo-module");
        request.setPluginVersion("0.1.2");
        request.setIdeVersion("2025.1");

        final StructuredImproveResponse structuredResponse =
                new StructuredImproveResponse();
        structuredResponse.setSummary("No structural changes");
        structuredResponse.setImprovedCode("class Example {}");
        structuredResponse.setChanges(List.of());
        structuredResponse.setRiskHint("none");
        structuredResponse.setConfidence("high");

        final AiImproveResult aiResult = new AiImproveResult(
                structuredResponse,
                null,
                "FAST",
                "java",
                false
        );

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
        )).thenReturn(aiResult);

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
        final AiController controller = new AiController(aiService, new AppProperties("j-aide", "0.1.3"));
        final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"%s\":null}".formatted(field)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadRequestWhenExplainJsonIsMalformed() throws Exception {
        final AiService aiService = mock(AiService.class);
        final AiController controller = new AiController(aiService, new AppProperties("j-aide", "0.1.3"));
        final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/ai/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadGatewayWhenOllamaReturnsServerError() throws Exception {
        final AiService aiService = mock(AiService.class, invocation -> {
            throw new InternalServerException("Test provider failure");
        });
        final AiController controller = new AiController(aiService, new AppProperties("j-aide", "0.1.3"));
        final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/ai/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"int sum = 2 + 3;\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("Ollama returned a server error. Please try again."));
    }

    @Test
    void shouldReturnGatewayTimeoutWhenOllamaTimesOut() throws Exception {
        final AiService aiService = mock(AiService.class, invocation -> {
            throw new TimeoutException("Test provider timeout");
        });
        final AiController controller = new AiController(aiService, new AppProperties("j-aide", "0.1.3"));
        final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/ai/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"int sum = 2 + 3;\"}"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.error").value("Ollama did not respond in time. Please try again."));
    }
}
