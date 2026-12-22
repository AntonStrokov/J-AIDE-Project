package com.antonstrokov.j_aide.core.service;

import dev.langchain4j.model.input.PromptTemplate;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptTemplatesTest {

    @Test
    void shouldNotForceJavaSpecificTestInstructionsForKotlin() {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate("kotlin");

        final String structuralContext =
                """
                        package demo
                        class Example
                        fun calculate(): Int""";

        final String prompt = template.apply(Map.of(
                "code", "fun calculate(): Int = 42",
                "structuralContext", structuralContext,
                "language", "kotlin",
                "fileName", "Example.kt",
                "lineStart", "1",
                "lineEnd", "1",
                "projectName", "demo-project",
                "moduleName", "demo-module"
        )).text();

        assertTrue(prompt.contains("kotlin"));
        assertTrue(prompt.contains(structuralContext));
        assertFalse(prompt.contains("Java test engineer"));
        assertFalse(prompt.contains("JUnit 5 / Mockito"));
        assertFalse(prompt.contains("обычный Java-код"));
    }

    @Test
    void shouldKeepJavaSpecificTestInstructionsForJava() {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate("java");

        final String structuralContext =
                """
                        package demo
                        class Example
                        int calculate()""";

        final String prompt = template.apply(Map.of(
                "code", "int calculate() { return 42; }",
                "structuralContext", structuralContext,
                "language", "java",
                "fileName", "Example.java",
                "lineStart", "1",
                "lineEnd", "1",
                "projectName", "demo-project",
                "moduleName", "demo-module"
        )).text();

        assertTrue(prompt.contains("Java test engineer"));
        assertTrue(prompt.contains("JUnit 5 / Mockito"));
        assertTrue(prompt.contains("обычный Java-код"));
        assertTrue(prompt.contains(structuralContext));
    }

    @Test
    void shouldRequireJavaGeneratedTestsToRespectProductionPackageContext() {
        final PromptTemplate template =
                AiPromptTemplates.resolveTestGenerationTemplate("java");

        final String structuralContext =
                """
                        package com.example
                        class Calculator
                        int add(int a, int b)""";

        final String prompt = template.apply(Map.of(
                "code", "int add(int a, int b) { return a + b; }",
                "structuralContext", structuralContext,
                "language", "java",
                "fileName", "Calculator.java",
                "lineStart", "5",
                "lineEnd", "7",
                "projectName", "demo-project",
                "moduleName", "demo-module"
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
                "code", "class Example { void main() {} }",
                "language", "java",
                "fileName", "Example.java",
                "lineStart", "1",
                "lineEnd", "1",
                "projectName", "demo-project",
                "moduleName", "demo-module"
        )).text();

        assertTrue(prompt.contains("\"changeFacts\""));
        assertTrue(prompt.contains("\"operation\""));
        assertTrue(prompt.contains("\"symbolKind\""));
        assertTrue(prompt.contains("\"before\""));
        assertTrue(prompt.contains("\"after\""));
    }
}
