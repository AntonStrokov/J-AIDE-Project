package com.antonstrokov.jaide.plugin.service;

import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_CLASS_DECLARATION;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_ADD_METHOD_SIGNATURE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.TEMP_DIRECTORY_PROPERTY;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideTestGenerationSourceValidationServiceTest
        extends LightJavaCodeInsightFixtureTestCase5 {

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldDetectSyntaxErrorsForJavaGeneratedTests() {
        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        final String testCode = """
                class CalculatorTest {
                    void shouldAdd() {
                        int result =
                    }
                }
                """;

        assertTrue(
                validationService.hasSyntaxErrors(
                        getFixture().getProject(),
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldNotHardBlockUnsupportedLanguageWithJavaParser() {
        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        final String testCode = """
                class CalculatorTest {
                    fun shouldAdd( {
                }
                """;

        assertFalse(
                validationService.hasSyntaxErrors(
                        getFixture().getProject(),
                        KOTLIN_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldDetectMissingTopLevelTypeForJavaGeneratedTests() {
        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        final String testCode = """
                package com.example;

                import org.junit.jupiter.api.Test;
                """;

        assertTrue(
                validationService.hasStructuralErrors(
                        getFixture().getProject(),
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldDetectUnresolvedSelectedClassReferenceInGeneratedJavaTest() {
        final String source = """
                package com.example;

                class Calculator {
                        int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

        final PsiFile sourceFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );

        final Document sourceDocument = getFixture().getDocument(sourceFile);

        final int selectionStart =
                source.indexOf(JAVA_ADD_METHOD_SIGNATURE);

        final String testCode = """
                package com.tests;

                class CalculatorTest {
                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                        }
                }
                """;

        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        assertTrue(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        selectionStart,
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldAcceptResolvedSelectedClassReferenceInGeneratedJavaTest() {
        final String source = """
                package com.example;

                public class Calculator {
                        public int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

        final PsiFile sourceFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );

        final Document sourceDocument = getFixture().getDocument(sourceFile);

        final int selectionStart =
                source.indexOf("public int add(int a, int b)");

        final String testCode = """
                package com.tests;

                import com.example.Calculator;

                class CalculatorTest {
                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                        }
                }
                """;

        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        assertFalse(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        selectionStart,
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldNotRejectGeneratedJavaTestWithoutSelectedClassReference() {
        final String source = """
                package com.example;

                class Calculator {
                        int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

        final PsiFile sourceFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );

        final Document sourceDocument = getFixture().getDocument(sourceFile);

        final int selectionStart =
                source.indexOf(JAVA_ADD_METHOD_SIGNATURE);

        final String testCode = """
                package com.tests;

                class CalculatorTest {
                        void placeholder() {
                        }
                }
                """;

        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        assertFalse(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        selectionStart,
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldDetectSelectedClassReferenceResolvedToDifferentClass() {
        final String source = """
                package com.example;

                class Calculator {
                        int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

        final PsiFile sourceFile = getFixture().configureByText(
                CALCULATOR_JAVA_FILE_NAME,
                source
        );

        final Document sourceDocument = getFixture().getDocument(sourceFile);

        final int selectionStart =
                source.indexOf(JAVA_ADD_METHOD_SIGNATURE);

        final String testCode = """
                package com.tests;

                class CalculatorTest {
                        static class Calculator {
                        }

                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                        }
                }
                """;

        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        assertTrue(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        selectionStart,
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }

    @Test
    void shouldAcceptSameClassReferenceForMethodAndClassSelection() {
        final String source = """
                package com.example;

                public class Calculator {
                        public int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

        getFixture().addFileToProject("com/example/Calculator.java", source);
        final PsiFile sourceFile = getFixture().configureFromTempProjectFile(
                "com/example/Calculator.java"
        );

        final Document sourceDocument = getFixture().getDocument(sourceFile);

        final String testCode = """
                package com.example;

                class CalculatorTest {
                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                                int result = calculator.add(2, 3);
                        }
                }
                """;

        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        assertFalse(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        source.indexOf("public int add(int a, int b)"),
                        JAVA_LANGUAGE,
                        testCode
                )
        );

        assertFalse(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        source.indexOf(CALCULATOR_CLASS_DECLARATION),
                        JAVA_LANGUAGE,
                        testCode
                )
        );
    }
}
