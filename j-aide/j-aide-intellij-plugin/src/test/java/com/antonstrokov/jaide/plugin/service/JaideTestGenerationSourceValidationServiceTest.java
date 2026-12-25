package com.antonstrokov.jaide.plugin.service;

import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestSupport.configureDocument;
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

    private static final String PACKAGE_PRIVATE_CALCULATOR_SOURCE = """
                package com.example;

                class Calculator {
                        int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

    private static final String PUBLIC_CALCULATOR_SOURCE = """
                package com.example;

                public class Calculator {
                        public int add(int a, int b) {
                                return a + b;
                        }
                }
                """;

    private static final String SYNTAX_ERROR_TEST_CODE = """
                class CalculatorTest {
                    void shouldAdd() {
                        int result =
                    }
                }
                """;

    private static final String UNSUPPORTED_LANGUAGE_TEST_CODE = """
                class CalculatorTest {
                    fun shouldAdd( {
                }
                """;

    private static final String MISSING_TYPE_TEST_CODE = """
                package com.example;

                import org.junit.jupiter.api.Test;
                """;

    private static final String UNRESOLVED_REFERENCE_TEST_CODE = """
                package com.tests;

                class CalculatorTest {
                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                        }
                }
                """;

    private static final String RESOLVED_REFERENCE_TEST_CODE = """
                package com.tests;

                import com.example.Calculator;

                class CalculatorTest {
                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                        }
                }
                """;

    private static final String NO_REFERENCE_TEST_CODE = """
                package com.tests;

                class CalculatorTest {
                        void placeholder() {
                        }
                }
                """;

    private static final String DIFFERENT_CLASS_REFERENCE_TEST_CODE = """
                package com.tests;

                class CalculatorTest {
                        static class Calculator {
                        }

                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                        }
                }
                """;

    private static final String SAME_CLASS_REFERENCE_TEST_CODE = """
                package com.example;

                class CalculatorTest {
                        void shouldAdd() {
                                Calculator calculator = new Calculator();
                                int result = calculator.add(2, 3);
                        }
                }
                """;

    private static final String PUBLIC_ADD_METHOD_SIGNATURE = "public int add(int a, int b)";

    private static final String CALCULATOR_SOURCE_PATH = "com/example/Calculator.java";

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldDetectSyntaxErrorsForJavaGeneratedTests() {
        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        final String testCode = SYNTAX_ERROR_TEST_CODE;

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

        final String testCode = UNSUPPORTED_LANGUAGE_TEST_CODE;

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

        final String testCode = MISSING_TYPE_TEST_CODE;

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
        final String source = PACKAGE_PRIVATE_CALCULATOR_SOURCE;

        final Document sourceDocument = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int selectionStart =
                source.indexOf(JAVA_ADD_METHOD_SIGNATURE);

        final String testCode = UNRESOLVED_REFERENCE_TEST_CODE;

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
        final String source = PUBLIC_CALCULATOR_SOURCE;

        final Document sourceDocument = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int selectionStart =
                source.indexOf(PUBLIC_ADD_METHOD_SIGNATURE);

        final String testCode = RESOLVED_REFERENCE_TEST_CODE;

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
        final String source = PACKAGE_PRIVATE_CALCULATOR_SOURCE;

        final Document sourceDocument = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int selectionStart =
                source.indexOf(JAVA_ADD_METHOD_SIGNATURE);

        final String testCode = NO_REFERENCE_TEST_CODE;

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
        final String source = PACKAGE_PRIVATE_CALCULATOR_SOURCE;

        final Document sourceDocument = configureDocument(getFixture(), CALCULATOR_JAVA_FILE_NAME, source);

        final int selectionStart =
                source.indexOf(JAVA_ADD_METHOD_SIGNATURE);

        final String testCode = DIFFERENT_CLASS_REFERENCE_TEST_CODE;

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
        final String source = PUBLIC_CALCULATOR_SOURCE;

        getFixture().addFileToProject(CALCULATOR_SOURCE_PATH, source);
        final PsiFile sourceFile = getFixture().configureFromTempProjectFile(
                CALCULATOR_SOURCE_PATH
        );

        final Document sourceDocument = getFixture().getDocument(sourceFile);

        final String testCode = SAME_CLASS_REFERENCE_TEST_CODE;

        final JaideTestGenerationSourceValidationService validationService =
                new JaideTestGenerationSourceValidationService();

        assertFalse(
                validationService.hasSelectedClassReferenceErrors(
                        getFixture().getProject(),
                        sourceDocument,
                        source.indexOf(PUBLIC_ADD_METHOD_SIGNATURE),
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
