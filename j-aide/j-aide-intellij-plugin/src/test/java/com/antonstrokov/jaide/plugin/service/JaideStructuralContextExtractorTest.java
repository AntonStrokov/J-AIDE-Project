package com.antonstrokov.jaide.plugin.service;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_CLASS_DECLARATION;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_KOTLIN_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_ADD_METHOD_SIGNATURE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.TEMP_DIRECTORY_PROPERTY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class JaideStructuralContextExtractorTest
        extends LightJavaCodeInsightFixtureTestCase5 {

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldExtractEnclosingJavaStructureWithoutMethodBodies() {
        final String source = """
                package com.example;

                class Calculator {
                    int add(int a, int b) {
                        return a + b;
                    }

                    int subtract(int a, int b) {
                        return a - b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                class Calculator
                int add(int a, int b)""", structuralContext);

        assertFalse(structuralContext.contains("return a + b"));
        assertFalse(structuralContext.contains("subtract"));
        assertFalse(structuralContext.contains("return a - b"));
    }

    @Test
    void shouldExtractEnclosingJavaStructureWhenSelectionStartsWithIndentation() {
        final String source = """
                package com.example;

                class Calculator {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionStart =
                source.lastIndexOf('\n', methodStart) + 1;

        final int selectionEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        assertEquals(
                ' ',
                source.charAt(selectionStart),
                "selection must start on indentation"
        );

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                selectionStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                class Calculator
                int add(int a, int b)""", structuralContext);
    }

    @Test
    void shouldOmitPackageLineForJavaDefaultPackage() {
        final String source = """
                class DefaultPackageSmoke {
                    int add(int a, int b) {
                        return a + b;
                    }

                    int subtract(int a, int b) {
                        return a - b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                "DefaultPackageSmoke.java",
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                class DefaultPackageSmoke
                int add(int a, int b)""", structuralContext);

        assertFalse(structuralContext.contains("package "));
        assertFalse(structuralContext.contains("subtract"));
        assertFalse(structuralContext.contains("return a - b"));
    }

    private int findRequiredOffset(
            String source,
            String marker,
            int fromIndex
    ) {
        final int offset = source.indexOf(marker, fromIndex);

        if (offset < 0) {
            fail("Marker was not found in source: " + marker);
        }

        return offset;
    }

    @Test
    void shouldPreserveJavaInterfaceDeclarationKind() {
        final String source = """
                package com.example;

                interface Calculator {
                    int add(int a, int b);
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = methodStart +
                "int add(int a, int b);".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                interface Calculator
                int add(int a, int b)""", structuralContext);
    }

    @Test
    void shouldPreserveJavaEnumDeclarationKind() {
        final String source = """
                package com.example;

                enum Operation {
                    ADD;

                    int apply(int a, int b) {
                        return a + b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                "Operation.java",
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                "int apply(int a, int b)",
                0
        );

        final int selectionEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                enum Operation
                int apply(int a, int b)""", structuralContext);
    }

    @Test
    void shouldPreserveJavaRecordDeclarationKind() {
        final String source = """
                package com.example;

                record Calculator(int value) {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                record Calculator
                int add(int a, int b)""", structuralContext);
    }

    @Test
    void shouldPreserveJavaAnnotationDeclarationKind() {
        final String source = """
                package com.example;

                @interface Validator {
                    String value();
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                "Validator.java",
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                "String value()",
                0
        );

        final int selectionEnd =
                methodStart + "String value();".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                @interface Validator
                String value()""", structuralContext);
    }

    @Test
    void shouldExtractKotlinStructuralContextWithoutMethodBody() {
        final String source = """
                package com.example
                class Calculator {
                    fun add(a: Int, b: Int): Int {
                        return a + b
                    }
                    fun subtract(a: Int, b: Int): Int {
                        return a - b
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_KOTLIN_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final int methodStart = findRequiredOffset(
                source,
                "fun add(a: Int, b: Int): Int",
                0
        );

        final int selectionEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertFalse(
                structuralContext.isBlank(),
                "Kotlin structural context must not be empty"
        );

        assertTrue(structuralContext.contains("package com.example"));
        assertTrue(structuralContext.contains("Calculator"));
        assertTrue(structuralContext.contains("add"));

        assertFalse(structuralContext.contains("return a + b"));
        assertFalse(structuralContext.contains("subtract"));
        assertFalse(structuralContext.contains("return a - b"));
    }

    @Test
    void shouldExtractStructureFromLatestDocumentState() {
        final String source = """
                package com.example;
                class Calculator {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);

        final String updatedMethod = """
                int multiply(int a, int b) {
                        return a * b;
                    }""";

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int methodEnd = findRequiredOffset(
                source,
                "\n    }",
                methodStart
        ) + "\n    }".length();

        WriteCommandAction.runWriteCommandAction(
                getFixture().getProject(),
                () -> document.replaceString(
                        methodStart,
                        methodEnd,
                        updatedMethod
                )
        );

        final int selectionEnd = methodStart + updatedMethod.length();

        final JaideStructuralContextExtractor extractor =
                new JaideStructuralContextExtractor();

        final String structuralContext = extractor.extract(
                getFixture().getProject(),
                document,
                methodStart,
                selectionEnd
        );

        assertEquals("""
                package com.example
                class Calculator
                int multiply(int a, int b)""", structuralContext);

        assertFalse(structuralContext.contains("return a * b"));
        assertFalse(structuralContext.contains("add"));
    }

    @Test
    void shouldExtractPackageAndClassWhenSelectionStartsAtClassDeclaration() {
        final String source = """
                package com.example;

                public class Calculator {
                    public int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

        final PsiFile psiFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );
        final Document document = getFixture().getDocument(psiFile);
        final int classStart = findRequiredOffset(
                source,
                CALCULATOR_CLASS_DECLARATION,
                0
        );

        final String structuralContext = new JaideStructuralContextExtractor().extract(
                getFixture().getProject(),
                document,
                classStart,
                source.length()
        );

        assertEquals(
                "package com.example\nclass Calculator",
                structuralContext
        );
    }
}
