package com.antonstrokov.j_aide.core.service;

import org.junit.jupiter.api.Test;

import static com.antonstrokov.j_aide.core.util.TestConstants.EXAMPLE_CODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.FAST_MODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptBuilderTest {

    private static final String STRUCTURAL_CONTEXT = "package demo";
    private static final String ERROR_TEXT = "IllegalStateException: example";
    private static final int LINE_START = 1;
    private static final int LINE_END = 4;

    @Test
    void shouldBuildFastPromptWithProvidedContext() {
        final String prompt = AiPromptBuilder.buildPrompt(
                FAST_MODE, EXAMPLE_CODE, JAVA_LANGUAGE, JAVA_FILE_NAME,
                LINE_START, LINE_END, PROJECT_NAME, MODULE_NAME
        );

        assertTrue(prompt.contains("Объясни код очень кратко"));
        assertTrue(prompt.contains("Имя проекта: %s".formatted(PROJECT_NAME)));
        assertTrue(prompt.contains("Имя модуля: %s".formatted(MODULE_NAME)));
        assertTrue(prompt.contains("Имя файла: %s".formatted(JAVA_FILE_NAME)));
        assertTrue(prompt.contains("Диапазон строк: %s-%s".formatted(LINE_START, LINE_END)));
        assertTrue(prompt.contains(EXAMPLE_CODE));
    }

    @Test
    void shouldBuildImprovePromptWithMissingContext() {
        final String prompt = AiPromptBuilder.buildImprovePrompt(
                EXAMPLE_CODE, JAVA_LANGUAGE, null, null, null, null, null
        );

        assertTrue(prompt.contains("Улучши данный код"));
        assertTrue(prompt.contains("Имя файла: not provided"));
        assertTrue(prompt.contains("Диапазон строк: not provided-not provided"));
        assertTrue(prompt.contains(EXAMPLE_CODE));
    }

    @Test
    void shouldBuildGenericTestPromptForKotlin() {
        final String prompt = AiPromptBuilder.buildTestGenerationPrompt(
                EXAMPLE_CODE, STRUCTURAL_CONTEXT, KOTLIN_LANGUAGE, null,
                null, null, PROJECT_NAME, MODULE_NAME
        );

        assertTrue(prompt.contains(KOTLIN_LANGUAGE));
        assertTrue(prompt.contains(STRUCTURAL_CONTEXT));
        assertFalse(prompt.contains("Java test engineer"));
    }

    @Test
    void shouldBuildErrorPromptWithErrorText() {
        final String prompt = AiPromptBuilder.buildErrorExplainPrompt(
                ERROR_TEXT, JAVA_LANGUAGE, JAVA_FILE_NAME,
                LINE_START, LINE_END, PROJECT_NAME, MODULE_NAME
        );

        assertTrue(prompt.contains("Текст ошибки:"));
        assertTrue(prompt.contains(ERROR_TEXT));
    }

    @Test
    void shouldAppendRetryInstructions() {
        final String prompt = AiPromptBuilder.buildRetryPrompt(EXAMPLE_CODE);

        assertTrue(prompt.startsWith(EXAMPLE_CODE));
        assertTrue(prompt.contains("Твой предыдущий ответ был невалидным."));
    }
}
