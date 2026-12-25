package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.dto.improve.AiImproveResult;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Locale;

import static com.antonstrokov.j_aide.core.util.TestConstants.EXAMPLE_CODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.FAST_MODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestConstants.KOTLIN_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestConstants.MAIN_METHOD_CODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.PROJECT_NAME;
import static com.antonstrokov.j_aide.core.util.TestSupport.createAiService;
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

    private static final String ADD_METHOD_CODE = "public int add(int a, int b) { return a + b; }";
    private static final String STRUCTURAL_CONTEXT_FILE_NAME = "StructuralContextSmoke.java";
    private static final String GENERATE_TESTS_PLUGIN_VERSION = "0.1.1";
    private static final String IMPROVE_PLUGIN_VERSION = "0.1.2";
    private static final String IDE_VERSION = "2025.1";
    private static final int STRUCTURAL_CONTEXT_START_LINE = 5;
    private static final int STRUCTURAL_CONTEXT_END_LINE = 7;
    private static final int MAX_INPUT_LENGTH = 10_000;
    private static final String GENERATED_TESTS_JSON = """
                {
                  "summary": "Generated tests",
                  "testCode": "class StructuralContextSmokeTest {}",
                  "testFramework": "JUnit 5",
                  "coveredScenarios": ["addition"],
                  "riskHint": "none",
                  "confidence": "high"
                }
                """;

    private static final String STRUCTURED_IMPROVEMENT_JSON = """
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
                """;

    private static final String IMPROVEMENT_WITHOUT_CHANGE_FACTS_JSON = """
                {
                  "summary": "Improved code",
                  "improvedCode": "class Example {}",
                  "changes": [
                    "Существенные изменения не требуются"
                  ],
                  "riskHint": "none",
                  "confidence": "high"
                }
                """;

    private static final String KOTLIN_TESTS_JSON = """
                    {
                      "summary": "Generated tests",
                      "testCode": "class ExampleTest {}",
                      "testFramework": "JUnit 5",
                      "coveredScenarios": ["example"],
                      "riskHint": "none",
                      "confidence": "high"
                    }
                    """;

    @Test
    void shouldIncludeStructuralContextInTestGenerationPrompt() {
        final OllamaChatModel model = mock(OllamaChatModel.class);

        when(model.chat(anyString())).thenReturn(GENERATED_TESTS_JSON);

        final AiService service = createAiService(model, MAX_INPUT_LENGTH);

        final String structuralContext = """
                package smoke
                class StructuralContextSmoke
                int add(int a, int b)
                """;

        service.generateTests(
                ADD_METHOD_CODE,
                structuralContext,
                FAST_MODE,
                JAVA_LANGUAGE,
                STRUCTURAL_CONTEXT_FILE_NAME,
                STRUCTURAL_CONTEXT_START_LINE,
                STRUCTURAL_CONTEXT_END_LINE,
                PROJECT_NAME,
                MODULE_NAME,
                GENERATE_TESTS_PLUGIN_VERSION,
                IDE_VERSION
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

        when(model.chat(anyString())).thenReturn(GENERATED_TESTS_JSON);

        final AiService service = createAiService(model, MAX_INPUT_LENGTH);

        final String structuralContext = "x".repeat(MAX_INPUT_LENGTH + 1);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateTests(
                        ADD_METHOD_CODE,
                        structuralContext,
                        FAST_MODE,
                        JAVA_LANGUAGE,
                        STRUCTURAL_CONTEXT_FILE_NAME,
                        STRUCTURAL_CONTEXT_START_LINE,
                        STRUCTURAL_CONTEXT_END_LINE,
                        PROJECT_NAME,
                        MODULE_NAME,
                        GENERATE_TESTS_PLUGIN_VERSION,
                        IDE_VERSION
                )
        );
    }

    @Test
    void shouldParseStructuredImproveChangeFacts() {
        final OllamaChatModel model = mock(OllamaChatModel.class);

        when(model.chat(anyString())).thenReturn(STRUCTURED_IMPROVEMENT_JSON);

        final AiService service = createAiService(model, MAX_INPUT_LENGTH);

        final AiImproveResult result = service.improve(
                MAIN_METHOD_CODE,
                FAST_MODE,
                JAVA_LANGUAGE,
                JAVA_FILE_NAME,
                1,
                1,
                PROJECT_NAME,
                MODULE_NAME,
                IMPROVE_PLUGIN_VERSION,
                IDE_VERSION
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

        when(model.chat(anyString())).thenReturn(IMPROVEMENT_WITHOUT_CHANGE_FACTS_JSON);

        final AiService service = createAiService(model, MAX_INPUT_LENGTH);

        final AiImproveResult result = service.improve(
                EXAMPLE_CODE,
                FAST_MODE,
                JAVA_LANGUAGE,
                JAVA_FILE_NAME,
                1,
                1,
                PROJECT_NAME,
                MODULE_NAME,
                IMPROVE_PLUGIN_VERSION,
                IDE_VERSION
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

            when(model.chat(anyString())).thenReturn(KOTLIN_TESTS_JSON);

            final AiService service = createAiService(model, MAX_INPUT_LENGTH);

            service.generateTests(
                    "fun example() {}",
                    null,
                    FAST_MODE,
                    "KOTLIN",
                    KOTLIN_FILE_NAME,
                    1,
                    1,
                    PROJECT_NAME,
                    MODULE_NAME,
                    GENERATE_TESTS_PLUGIN_VERSION,
                    IDE_VERSION
            );

            final ArgumentCaptor<String> promptCaptor =
                    ArgumentCaptor.forClass(String.class);

            verify(model).chat(promptCaptor.capture());

            assertTrue(
                    promptCaptor.getValue()
                            .contains(KOTLIN_LANGUAGE)
            );
        } finally {
            Locale.setDefault(originalLocale);
        }
    }
}
