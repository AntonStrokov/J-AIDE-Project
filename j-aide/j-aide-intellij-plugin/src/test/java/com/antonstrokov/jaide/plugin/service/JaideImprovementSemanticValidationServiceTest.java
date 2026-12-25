package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveChangeFact;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

import static com.antonstrokov.jaide.plugin.util.TestConstants.IMPROVED_METHOD_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.METHOD_SYMBOL_KIND;
import static com.antonstrokov.jaide.plugin.util.TestConstants.ORIGINAL_METHOD_NAME;
import static com.antonstrokov.jaide.plugin.util.TestSupport.createMethodRenameFact;

public class JaideImprovementSemanticValidationServiceTest
        extends BasePlatformTestCase {

    private static final String ORIGINAL_CODE = """
                class Example {
                    void main() {
                    }
                }
                """;
    private static final String RENAMED_CODE = """
                class Example {
                    void executeProgram() {
                    }
                }
                """;
    private static final String ORIGINAL_METHOD_BODY_CODE = """
                class Example {
                    void main() {
                        System.out.println("Hello");
                    }
                }
                """;
    private static final String CHANGED_BODY_WITHOUT_RENAME_CODE = """
                class Example {
                    void main() {
                        System.out.println("Hello, world!");
                    }
                }
                """;
    private static final String OVERLOADED_ORIGINAL_CODE = """
                class Example {
                    void main() {
                    }

                    void main(int value) {
                    }
                }
                """;
    private static final String OVERLOADED_IMPROVED_CODE = """
                class Example {
                    void executeProgram() {
                    }

                    void main(int value) {
                    }
                }
                """;
    private static final String TWO_METHODS_ORIGINAL_CODE = """
                class Example {
                    void main() {
                    }

                    int load() {
                        return 1;
                    }
                }
                """;
    private static final String TWO_METHODS_CONSISTENT_CODE = """
                class Example {
                    void executeProgram() {
                    }

                    int loadData() {
                        return 1;
                    }
                }
                """;
    private static final String TWO_METHODS_INCONSISTENT_CODE = """
                class Example {
                    void executeProgram() {
                    }

                    int load() {
                        return 2;
                    }
                }
                """;

    private static final String ORIGINAL_SECOND_METHOD = "load";
    private static final String IMPROVED_SECOND_METHOD = "loadData";
    private static final String UNSUPPORTED_OPERATION = "move";

    public void testShouldConfirmRealJavaMethodRename() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final JaideChangeVerificationResult result = service.verifyJavaMethodRename(
                getProject(), ORIGINAL_CODE, RENAMED_CODE, ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME);

        assertEquals(JaideChangeVerificationResult.CONSISTENT, result);
    }

    public void testShouldRejectClaimedRenameWhenOriginalMethodStillExists() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final JaideChangeVerificationResult result = service.verifyJavaMethodRename(
                getProject(), ORIGINAL_METHOD_BODY_CODE, CHANGED_BODY_WITHOUT_RENAME_CODE,
                ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME);

        assertEquals(JaideChangeVerificationResult.INCONSISTENT, result);
    }

    public void testShouldNotVerifyAmbiguousOverloadedMethodRename() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final JaideChangeVerificationResult result = service.verifyJavaMethodRename(
                getProject(), OVERLOADED_ORIGINAL_CODE, OVERLOADED_IMPROVED_CODE,
                ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME);

        assertEquals(JaideChangeVerificationResult.NOT_VERIFIABLE, result);
    }

    public void testShouldVerifySingleStructuredJavaMethodRenameFact() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final JaideChangeVerificationResult result = service.verifyJavaChangeFacts(
                getProject(), ORIGINAL_CODE, RENAMED_CODE,
                List.of(createMethodRenameFact(ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME)));

        assertEquals(JaideChangeVerificationResult.CONSISTENT, result);
    }

    public void testShouldVerifyMultipleConsistentStructuredJavaMethodRenameFacts() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();
        final List<JaideImproveChangeFact> facts = List.of(
                createMethodRenameFact(ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME),
                createMethodRenameFact(ORIGINAL_SECOND_METHOD, IMPROVED_SECOND_METHOD)
        );

        final JaideChangeVerificationResult result = service.verifyJavaChangeFacts(
                getProject(), TWO_METHODS_ORIGINAL_CODE, TWO_METHODS_CONSISTENT_CODE, facts);

        assertEquals(JaideChangeVerificationResult.CONSISTENT, result);
    }

    public void testShouldReturnInconsistentWhenAnyStructuredFactIsInconsistent() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();
        final List<JaideImproveChangeFact> facts = List.of(
                createMethodRenameFact(ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME),
                createMethodRenameFact(ORIGINAL_SECOND_METHOD, IMPROVED_SECOND_METHOD)
        );

        final JaideChangeVerificationResult result = service.verifyJavaChangeFacts(
                getProject(), TWO_METHODS_ORIGINAL_CODE, TWO_METHODS_INCONSISTENT_CODE, facts);

        assertEquals(JaideChangeVerificationResult.INCONSISTENT, result);
    }

    public void testShouldNotVerifyUnsupportedStructuredChangeFact() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();
        final JaideImproveChangeFact fact = new JaideImproveChangeFact(
                UNSUPPORTED_OPERATION, METHOD_SYMBOL_KIND, ORIGINAL_METHOD_NAME, IMPROVED_METHOD_NAME);

        final JaideChangeVerificationResult result = service.verifyJavaChangeFacts(
                getProject(), ORIGINAL_CODE, RENAMED_CODE, List.of(fact));

        assertEquals(JaideChangeVerificationResult.NOT_VERIFIABLE, result);
    }

    public void testShouldNotVerifyMissingStructuredChangeFacts() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        assertEquals(JaideChangeVerificationResult.NOT_VERIFIABLE,
                service.verifyJavaChangeFacts(getProject(), ORIGINAL_CODE, RENAMED_CODE, null));
        assertEquals(JaideChangeVerificationResult.NOT_VERIFIABLE,
                service.verifyJavaChangeFacts(getProject(), ORIGINAL_CODE, RENAMED_CODE, List.of()));
    }
}
