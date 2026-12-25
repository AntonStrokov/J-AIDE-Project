package com.antonstrokov.jaide.plugin.service;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.TEMP_DIRECTORY_PROPERTY;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideJavaTestSourceValidationServiceTest
        extends LightJavaCodeInsightFixtureTestCase5 {

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldDetectJavaSyntaxError() {
        final JaideJavaTestSourceValidationService validationService =
                new JaideJavaTestSourceValidationService();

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
                        testCode
                )
        );
    }

    @Test
    void shouldAcceptSyntacticallyValidJavaSource() {
        final JaideJavaTestSourceValidationService validationService =
                new JaideJavaTestSourceValidationService();

        final String testCode = """
                class CalculatorTest {
                    void shouldAdd() {
                        int result = 2 + 2;
                    }
                }
                """;

        assertFalse(
                validationService.hasSyntaxErrors(
                        getFixture().getProject(),
                        testCode
                )
        );
    }

    @Test
    void shouldRejectJavaSourceWithoutTopLevelTypeDeclaration() {
        final JaideJavaTestSourceValidationService validationService =
                new JaideJavaTestSourceValidationService();

        final String testCode = """
                package com.example;

                import org.junit.jupiter.api.Test;
                """;

        assertFalse(
                validationService.hasTopLevelTypeDeclaration(
                        getFixture().getProject(),
                        testCode
                )
        );
    }

    @Test
    void shouldDetectTopLevelTypeDeclaration() {
        final JaideJavaTestSourceValidationService validationService =
                new JaideJavaTestSourceValidationService();

        final String testCode = """
                import org.junit.jupiter.api.Test;

                class CalculatorTest {
                    @Test
                    void shouldAdd() {
                    }
                }
                """;

        assertTrue(
                validationService.hasTopLevelTypeDeclaration(
                        getFixture().getProject(),
                        testCode
                )
        );
    }
}
