package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiServiceTest {

    @Test
    void shouldIncludeStructuralContextInTestGenerationPrompt() {
        final OllamaChatModel model = mock(OllamaChatModel.class);

        final AiProperties aiProperties = new AiProperties(
                null,
                new AiProperties.Limits(10_000, 10_000, 10_000)
        );

        final ObjectMapper objectMapper = new ObjectMapper();

        when(model.chat(anyString())).thenReturn("""
                {
                  "summary": "Generated tests",
                  "testCode": "class StructuralContextSmokeTest {}",
                  "testFramework": "JUnit 5",
                  "coveredScenarios": ["addition"],
                  "riskHint": "none",
                  "confidence": "high"
                }
                """);

        final AiService service = new AiService(
                model,
                aiProperties,
                objectMapper
        );

        final String structuralContext = """
                package smoke
                class StructuralContextSmoke
                int add(int a, int b)
                """;

        service.generateTests(
                "public int add(int a, int b) { return a + b; }",
                structuralContext,
                "FAST",
                "java",
                "StructuralContextSmoke.java",
                5,
                7,
                "demo-project",
                "demo-module",
                "0.1.1",
                "2025.1"
        );

        final ArgumentCaptor<String> promptCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(model).chat(promptCaptor.capture());

        final String prompt = promptCaptor.getValue();

        assertTrue(prompt.contains(structuralContext));
    }

    @Test
    void shouldRejectStructuralContextThatIsTooLong() {
        final OllamaChatModel model = mock(OllamaChatModel.class);

        final AiProperties aiProperties = new AiProperties(
                null,
                new AiProperties.Limits(10_000, 10_000, 10_000)
        );

        final ObjectMapper objectMapper = new ObjectMapper();

        when(model.chat(anyString())).thenReturn("""
                {
                  "summary": "Generated tests",
                  "testCode": "class StructuralContextSmokeTest {}",
                  "testFramework": "JUnit 5",
                  "coveredScenarios": ["addition"],
                  "riskHint": "none",
                  "confidence": "high"
                }
                """);

        final AiService service = new AiService(
                model,
                aiProperties,
                objectMapper
        );

        final String structuralContext = "x".repeat(10_001);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateTests(
                        "public int add(int a, int b) { return a + b; }",
                        structuralContext,
                        "FAST",
                        "java",
                        "StructuralContextSmoke.java",
                        5,
                        7,
                        "demo-project",
                        "demo-module",
                        "0.1.1",
                        "2025.1"
                )
        );
    }

    @Test
    void shouldParseStructuredImproveChangeFacts() {
        final OllamaChatModel model = mock(OllamaChatModel.class);

        final AiProperties aiProperties = new AiProperties(
                null,
                new AiProperties.Limits(10_000, 10_000, 10_000)
        );

        final ObjectMapper objectMapper = new ObjectMapper();

        when(model.chat(anyString())).thenReturn("""
                {
                  "summary": "Improved method name",
                  "improvedCode": "class Example { void executeProgram() {} }",
                  "changes": [
                    "Метод main переименован в executeProgram"
                  ],
                  "changeFacts": [
                    {
                      "operation": "rename",
                      "symbolKind": "method",
                      "before": "main",
                      "after": "executeProgram"
                    }
                  ],
                  "riskHint": "none",
                  "confidence": "high"
                }
                """);

        final AiService service = new AiService(
                model,
                aiProperties,
                objectMapper
        );

        final AiImproveResult result = service.improve(
                "class Example { void main() {} }",
                "FAST",
                "java",
                "Example.java",
                1,
                1,
                "demo-project",
                "demo-module",
                "0.1.2",
                "2025.1"
        );

        assertNotNull(result.getImprovement());
        assertNotNull(result.getImprovement().getChangeFacts());
        assertEquals(
                1,
                result.getImprovement().getChangeFacts().size()
        );

        final var changeFact =
                result.getImprovement()
                        .getChangeFacts()
                        .getFirst();

        assertEquals("rename", changeFact.getOperation());
        assertEquals("method", changeFact.getSymbolKind());
        assertEquals("main", changeFact.getBefore());
        assertEquals("executeProgram", changeFact.getAfter());
    }

    @Test
    void shouldAllowImproveResponseWithoutChangeFacts() {
        final OllamaChatModel model = mock(OllamaChatModel.class);

        final AiProperties aiProperties = new AiProperties(
                null,
                new AiProperties.Limits(10_000, 10_000, 10_000)
        );

        final ObjectMapper objectMapper = new ObjectMapper();

        when(model.chat(anyString())).thenReturn("""
                {
                  "summary": "Improved code",
                  "improvedCode": "class Example {}",
                  "changes": [
                    "Существенные изменения не требуются"
                  ],
                  "riskHint": "none",
                  "confidence": "high"
                }
                """);

        final AiService service = new AiService(
                model,
                aiProperties,
                objectMapper
        );

        final AiImproveResult result = service.improve(
                "class Example {}",
                "FAST",
                "java",
                "Example.java",
                1,
                1,
                "demo-project",
                "demo-module",
                "0.1.2",
                "2025.1"
        );

        assertNotNull(result.getImprovement());
        assertNull(result.getRawJson());
        assertNull(result.getImprovement().getChangeFacts());
    }

    @Test
    void shouldNormalizeLanguageIndependentlyOfDefaultLocale() {
        final Locale originalLocale = Locale.getDefault();

        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));

            final OllamaChatModel model = mock(OllamaChatModel.class);

            final AiProperties aiProperties = new AiProperties(
                    null,
                    new AiProperties.Limits(10_000, 10_000, 10_000)
            );

            when(model.chat(anyString())).thenReturn("""
                    {
                      "summary": "Generated tests",
                      "testCode": "class ExampleTest {}",
                      "testFramework": "JUnit 5",
                      "coveredScenarios": ["example"],
                      "riskHint": "none",
                      "confidence": "high"
                    }
                    """);

            final AiService service = new AiService(
                    model,
                    aiProperties,
                    new ObjectMapper()
            );

            service.generateTests(
                    "fun example() {}",
                    null,
                    "FAST",
                    "KOTLIN",
                    "Example.kt",
                    1,
                    1,
                    "demo-project",
                    "demo-module",
                    "0.1.1",
                    "2025.1"
            );

            final ArgumentCaptor<String> promptCaptor =
                    ArgumentCaptor.forClass(String.class);

            verify(model).chat(promptCaptor.capture());

            assertTrue(
                    promptCaptor.getValue()
                            .contains("kotlin")
            );
        } finally {
            Locale.setDefault(originalLocale);
        }
    }
}
