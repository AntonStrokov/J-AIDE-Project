package com.antonstrokov.j_aide.core.service;

import dev.langchain4j.model.input.PromptTemplate;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestConstants.KOTLIN_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestConstants.MAIN_METHOD_CODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.j_aide.core.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptTemplatesTest {

    private static final String FIELD_CODE = "code";
    private static final String FIELD_STRUCTURAL_CONTEXT = "structuralContext";
    private static final String FIELD_LANGUAGE = "language";
    private static final String FIELD_FILE_NAME = "fileName";
    private static final String FIELD_LINE_START = "lineStart";
    private static final String FIELD_LINE_END = "lineEnd";
    private static final String FIELD_PROJECT_NAME = "projectName";
    private static final String FIELD_MODULE_NAME = "moduleName";
    private static final String FIRST_LINE_TEXT = "1";
    private static final String JAVA_TEST_ENGINEER = "Java test engineer";
    private static final String JAVA_TEST_FRAMEWORK = "JUnit 5 / Mockito";
    private static final String JAVA_CODE_INSTRUCTION = "обычный Java-код";

    @Test
    void shouldNotForceJavaSpecificTestInstructionsForKotlin() {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate(KOTLIN_LANGUAGE);

        final String structuralContext =
                """
                        package demo
                        class Example
                        fun calculate(): Int""";

        final String prompt = template.apply(Map.of(
                FIELD_CODE, "fun calculate(): Int = 42",
                FIELD_STRUCTURAL_CONTEXT, structuralContext,
                FIELD_LANGUAGE, KOTLIN_LANGUAGE,
                FIELD_FILE_NAME, KOTLIN_FILE_NAME,
                FIELD_LINE_START, FIRST_LINE_TEXT,
                FIELD_LINE_END, FIRST_LINE_TEXT,
                FIELD_PROJECT_NAME, PROJECT_NAME,
                FIELD_MODULE_NAME, MODULE_NAME
        )).text();

        assertTrue(prompt.contains(KOTLIN_LANGUAGE));
        assertTrue(prompt.contains(structuralContext));
        assertFalse(prompt.contains(JAVA_TEST_ENGINEER));
        assertFalse(prompt.contains(JAVA_TEST_FRAMEWORK));
        assertFalse(prompt.contains(JAVA_CODE_INSTRUCTION));
    }

    @Test
    void shouldKeepJavaSpecificTestInstructionsForJava() {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate(JAVA_LANGUAGE);

        final String structuralContext =
                """
                        package demo
                        class Example
                        int calculate()""";

        final String prompt = template.apply(Map.of(
                FIELD_CODE, "int calculate() { return 42; }",
                FIELD_STRUCTURAL_CONTEXT, structuralContext,
                FIELD_LANGUAGE, JAVA_LANGUAGE,
                FIELD_FILE_NAME, JAVA_FILE_NAME,
                FIELD_LINE_START, FIRST_LINE_TEXT,
                FIELD_LINE_END, FIRST_LINE_TEXT,
                FIELD_PROJECT_NAME, PROJECT_NAME,
                FIELD_MODULE_NAME, MODULE_NAME
        )).text();

        assertTrue(prompt.contains(JAVA_TEST_ENGINEER));
        assertTrue(prompt.contains(JAVA_TEST_FRAMEWORK));
        assertTrue(prompt.contains(JAVA_CODE_INSTRUCTION));
        assertTrue(prompt.contains(structuralContext));
    }

    @Test
    void shouldRequireJavaGeneratedTestsToRespectProductionPackageContext() {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate(JAVA_LANGUAGE);

        final String structuralContext =
                """
                        package com.example
                        class Calculator
                        int add(int a, int b)""";

        final String prompt = template.apply(Map.of(
                FIELD_CODE, "int add(int a, int b) { return a + b; }",
                FIELD_STRUCTURAL_CONTEXT, structuralContext,
                FIELD_LANGUAGE, JAVA_LANGUAGE,
                FIELD_FILE_NAME, "Calculator.java",
                FIELD_LINE_START, "5",
                FIELD_LINE_END, "7",
                FIELD_PROJECT_NAME, PROJECT_NAME,
                FIELD_MODULE_NAME, MODULE_NAME
        )).text();

        assertTrue(
                prompt.contains(
                        "Если structuralContext содержит package production-класса"
                )
        );

        assertTrue(
                prompt.contains(
                        "Предпочтительно помещай тест в тот же package"
                )
        );

        assertTrue(
                prompt.contains(
                        "Если тест находится в другом package, добавь корректный import production-класса"
                )
        );
    }

    @Test
    void shouldRequireStructuredImproveChangeFacts() {
        final PromptTemplate template =
                AiPromptTemplates.resolveImproveTemplate();

        final String prompt = template.apply(Map.of(
                FIELD_CODE, MAIN_METHOD_CODE,
                FIELD_LANGUAGE, JAVA_LANGUAGE,
                FIELD_FILE_NAME, JAVA_FILE_NAME,
                FIELD_LINE_START, FIRST_LINE_TEXT,
                FIELD_LINE_END, FIRST_LINE_TEXT,
                FIELD_PROJECT_NAME, PROJECT_NAME,
                FIELD_MODULE_NAME, MODULE_NAME
        )).text();

        assertTrue(prompt.contains("\"changeFacts\""));
        assertTrue(prompt.contains("\"operation\""));
        assertTrue(prompt.contains("\"symbolKind\""));
        assertTrue(prompt.contains("\"before\""));
        assertTrue(prompt.contains("\"after\""));
    }
}
