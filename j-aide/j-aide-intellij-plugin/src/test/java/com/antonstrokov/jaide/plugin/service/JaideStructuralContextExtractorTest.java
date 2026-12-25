package com.antonstrokov.jaide.plugin.service;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestSupport.configureDocument;
import static com.antonstrokov.jaide.plugin.util.TestSupport.findRequiredEndOffset;
import static com.antonstrokov.jaide.plugin.util.TestSupport.findRequiredOffset;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_CLASS_DECLARATION;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_KOTLIN_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_ADD_METHOD_SIGNATURE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.TEMP_DIRECTORY_PROPERTY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideStructuralContextExtractorTest
        extends LightJavaCodeInsightFixtureTestCase5 {

    private static final String JAVA_MULTIPLE_METHODS_SOURCE = """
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

    private static final String JAVA_SINGLE_METHOD_SOURCE = """
                package com.example;

                class Calculator {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

    private static final String JAVA_DEFAULT_PACKAGE_SOURCE = """
                class DefaultPackageSmoke {
                    int add(int a, int b) {
                        return a + b;
                    }

                    int subtract(int a, int b) {
                        return a - b;
                    }
                }
                """;

    private static final String JAVA_INTERFACE_SOURCE = """
                package com.example;

                interface Calculator {
                    int add(int a, int b);
                }
                """;

    private static final String JAVA_ENUM_SOURCE = """
                package com.example;

                enum Operation {
                    ADD;

                    int apply(int a, int b) {
                        return a + b;
                    }
                }
                """;

    private static final String JAVA_RECORD_SOURCE = """
                package com.example;

                record Calculator(int value) {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

    private static final String JAVA_ANNOTATION_SOURCE = """
                package com.example;

                @interface Validator {
                    String value();
                }
                """;

    private static final String KOTLIN_SOURCE = """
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

    private static final String JAVA_UPDATED_DOCUMENT_SOURCE = """
                package com.example;
                class Calculator {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

    private static final String JAVA_CLASS_SELECTION_SOURCE = """
                package com.example;

                public class Calculator {
                    public int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

    private static final String UPDATED_METHOD = """
                int multiply(int a, int b) {
                        return a * b;
                    }""";

    private static final String EXPECTED_JAVA_STRUCTURE = """
                package com.example
                class Calculator
                int add(int a, int b)""";

    private static final String METHOD_END_MARKER = "\n    }";

    private static final String ADD_METHOD_BODY = "return a + b";

    private static final String SUBTRACT_METHOD_NAME = "subtract";

    private static final String SUBTRACT_METHOD_BODY = "return a - b";

    private static final String ADD_METHOD_NAME = "add";

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldExtractEnclosingJavaStructureWithoutMethodBodies() {
        final String source = JAVA_MULTIPLE_METHODS_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals(EXPECTED_JAVA_STRUCTURE, structuralContext);

        assertFalse(structuralContext.contains(ADD_METHOD_BODY));
        assertFalse(structuralContext.contains(SUBTRACT_METHOD_NAME));
        assertFalse(structuralContext.contains(SUBTRACT_METHOD_BODY));
    }

    @Test
    void shouldExtractEnclosingJavaStructureWhenSelectionStartsWithIndentation() {
        final String source = JAVA_SINGLE_METHOD_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionStart =
                source.lastIndexOf('\n', methodStart) + 1;

        final int selectionEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        assertEquals(
                ' ',
                source.charAt(selectionStart),
                "selection must start on indentation"
        );

        final String structuralContext = extractContext(document, selectionStart, selectionEnd);

        assertEquals(EXPECTED_JAVA_STRUCTURE, structuralContext);
    }

    @Test
    void shouldOmitPackageLineForJavaDefaultPackage() {
        final String source = JAVA_DEFAULT_PACKAGE_SOURCE;

        final Document document = configureDocument(getFixture(), "DefaultPackageSmoke.java", source);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals("""
                class DefaultPackageSmoke
                int add(int a, int b)""", structuralContext);

        assertFalse(structuralContext.contains("package "));
        assertFalse(structuralContext.contains(SUBTRACT_METHOD_NAME));
        assertFalse(structuralContext.contains(SUBTRACT_METHOD_BODY));
    }

    @Test
    void shouldPreserveJavaInterfaceDeclarationKind() {
        final String source = JAVA_INTERFACE_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = methodStart +
                "int add(int a, int b);".length();

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals("""
                package com.example
                interface Calculator
                int add(int a, int b)""", structuralContext);
    }

    @Test
    void shouldPreserveJavaEnumDeclarationKind() {
        final String source = JAVA_ENUM_SOURCE;

        final Document document = configureDocument(getFixture(), "Operation.java", source);

        final int methodStart = findRequiredOffset(
                source,
                "int apply(int a, int b)",
                0
        );

        final int selectionEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals("""
                package com.example
                enum Operation
                int apply(int a, int b)""", structuralContext);
    }

    @Test
    void shouldPreserveJavaRecordDeclarationKind() {
        final String source = JAVA_RECORD_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int selectionEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals("""
                package com.example
                record Calculator
                int add(int a, int b)""", structuralContext);
    }

    @Test
    void shouldPreserveJavaAnnotationDeclarationKind() {
        final String source = JAVA_ANNOTATION_SOURCE;

        final Document document = configureDocument(getFixture(), "Validator.java", source);

        final int methodStart = findRequiredOffset(
                source,
                "String value()",
                0
        );

        final int selectionEnd =
                methodStart + "String value();".length();

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals("""
                package com.example
                @interface Validator
                String value()""", structuralContext);
    }

    @Test
    void shouldExtractKotlinStructuralContextWithoutMethodBody() {
        final String source = KOTLIN_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_KOTLIN_FILE_NAME, source);

        final int methodStart = findRequiredOffset(
                source,
                "fun add(a: Int, b: Int): Int",
                0
        );

        final int selectionEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertFalse(
                structuralContext.isBlank(),
                "Kotlin structural context must not be empty"
        );

        assertTrue(structuralContext.contains("package com.example"));
        assertTrue(structuralContext.contains("Calculator"));
        assertTrue(structuralContext.contains(ADD_METHOD_NAME));

        assertFalse(structuralContext.contains(ADD_METHOD_BODY));
        assertFalse(structuralContext.contains(SUBTRACT_METHOD_NAME));
        assertFalse(structuralContext.contains(SUBTRACT_METHOD_BODY));
    }

    @Test
    void shouldExtractStructureFromLatestDocumentState() {
        final String source = JAVA_UPDATED_DOCUMENT_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final String updatedMethod = UPDATED_METHOD;

        final int methodStart = findRequiredOffset(
                source,
                JAVA_ADD_METHOD_SIGNATURE,
                0
        );

        final int methodEnd = findRequiredEndOffset(source, METHOD_END_MARKER, methodStart);

        WriteCommandAction.runWriteCommandAction(
                getFixture().getProject(),
                () -> document.replaceString(
                        methodStart,
                        methodEnd,
                        updatedMethod
                )
        );

        final int selectionEnd = methodStart + updatedMethod.length();

        final String structuralContext = extractContext(document, methodStart, selectionEnd);

        assertEquals("""
                package com.example
                class Calculator
                int multiply(int a, int b)""", structuralContext);

        assertFalse(structuralContext.contains("return a * b"));
        assertFalse(structuralContext.contains(ADD_METHOD_NAME));
    }

    @Test
    void shouldExtractPackageAndClassWhenSelectionStartsAtClassDeclaration() {
        final String source = JAVA_CLASS_SELECTION_SOURCE;

        final Document document = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);
        final int classStart = findRequiredOffset(
                source,
                CALCULATOR_CLASS_DECLARATION,
                0
        );

        final String structuralContext = extractContext(document, classStart, source.length());

        assertEquals(
                "package com.example\nclass Calculator",
                structuralContext
        );
    }

    private String extractContext(Document document, int selectionStart, int selectionEnd) {
        return new JaideStructuralContextExtractor().extract(
                getFixture().getProject(), document, selectionStart, selectionEnd);
    }
}
