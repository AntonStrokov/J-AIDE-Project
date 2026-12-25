package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveChangeFact;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

import static com.antonstrokov.jaide.plugin.util.TestConstants.IMPROVED_METHOD_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.METHOD_SYMBOL_KIND;
import static com.antonstrokov.jaide.plugin.util.TestConstants.ORIGINAL_METHOD_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.RENAME_OPERATION;

public class JaideImprovementSemanticValidationServiceTest
        extends BasePlatformTestCase {

    public void testShouldConfirmRealJavaMethodRename() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaMethodRename(
                        getProject(),
                        originalCode,
                        improvedCode,
                        ORIGINAL_METHOD_NAME,
                        IMPROVED_METHOD_NAME
                );

        assertEquals(
                JaideChangeVerificationResult.CONSISTENT,
                result
        );
    }

    public void testShouldRejectClaimedRenameWhenOriginalMethodStillExists() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                        System.out.println("Hello");
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void main() {
                        System.out.println("Hello, world!");
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaMethodRename(
                        getProject(),
                        originalCode,
                        improvedCode,
                        ORIGINAL_METHOD_NAME,
                        IMPROVED_METHOD_NAME
                );

        assertEquals(
                JaideChangeVerificationResult.INCONSISTENT,
                result
        );
    }

    public void testShouldNotVerifyAmbiguousOverloadedMethodRename() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }

                    void main(int value) {
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }

                    void main(int value) {
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaMethodRename(
                        getProject(),
                        originalCode,
                        improvedCode,
                        ORIGINAL_METHOD_NAME,
                        IMPROVED_METHOD_NAME
                );

        assertEquals(
                JaideChangeVerificationResult.NOT_VERIFIABLE,
                result
        );
    }

    public void testShouldVerifySingleStructuredJavaMethodRenameFact() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaChangeFacts(
                        getProject(),
                        originalCode,
                        improvedCode,
                        List.of(
                                new JaideImproveChangeFact(
                                        RENAME_OPERATION,
                                        METHOD_SYMBOL_KIND,
                                        ORIGINAL_METHOD_NAME,
                                        IMPROVED_METHOD_NAME
                                )
                        )
                );

        assertEquals(
                JaideChangeVerificationResult.CONSISTENT,
                result
        );
    }

    public void testShouldVerifyMultipleConsistentStructuredJavaMethodRenameFacts() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }

                    int load() {
                        return 1;
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }

                    int loadData() {
                        return 1;
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaChangeFacts(
                        getProject(),
                        originalCode,
                        improvedCode,
                        List.of(
                                new JaideImproveChangeFact(
                                        RENAME_OPERATION,
                                        METHOD_SYMBOL_KIND,
                                        ORIGINAL_METHOD_NAME,
                                        IMPROVED_METHOD_NAME
                                ),
                                new JaideImproveChangeFact(
                                        RENAME_OPERATION,
                                        METHOD_SYMBOL_KIND,
                                        "load",
                                        "loadData"
                                )
                        )
                );

        assertEquals(
                JaideChangeVerificationResult.CONSISTENT,
                result
        );
    }

    public void testShouldReturnInconsistentWhenAnyStructuredFactIsInconsistent() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }

                    int load() {
                        return 1;
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }

                    int load() {
                        return 2;
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaChangeFacts(
                        getProject(),
                        originalCode,
                        improvedCode,
                        List.of(
                                new JaideImproveChangeFact(
                                        RENAME_OPERATION,
                                        METHOD_SYMBOL_KIND,
                                        ORIGINAL_METHOD_NAME,
                                        IMPROVED_METHOD_NAME
                                ),
                                new JaideImproveChangeFact(
                                        RENAME_OPERATION,
                                        METHOD_SYMBOL_KIND,
                                        "load",
                                        "loadData"
                                )
                        )
                );

        assertEquals(
                JaideChangeVerificationResult.INCONSISTENT,
                result
        );
    }

    public void testShouldNotVerifyUnsupportedStructuredChangeFact() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }
                }
                """;

        final JaideChangeVerificationResult result =
                service.verifyJavaChangeFacts(
                        getProject(),
                        originalCode,
                        improvedCode,
                        List.of(
                                new JaideImproveChangeFact(
                                        "move",
                                        METHOD_SYMBOL_KIND,
                                        ORIGINAL_METHOD_NAME,
                                        IMPROVED_METHOD_NAME
                                )
                        )
                );

        assertEquals(
                JaideChangeVerificationResult.NOT_VERIFIABLE,
                result
        );
    }

    public void testShouldNotVerifyMissingStructuredChangeFacts() {
        final JaideImprovementSemanticValidationService service =
                new JaideImprovementSemanticValidationService();

        final String originalCode = """
                class Example {
                    void main() {
                    }
                }
                """;

        final String improvedCode = """
                class Example {
                    void executeProgram() {
                    }
                }
                """;

        assertEquals(
                JaideChangeVerificationResult.NOT_VERIFIABLE,
                service.verifyJavaChangeFacts(
                        getProject(),
                        originalCode,
                        improvedCode,
                        null
                )
        );

        assertEquals(
                JaideChangeVerificationResult.NOT_VERIFIABLE,
                service.verifyJavaChangeFacts(
                        getProject(),
                        originalCode,
                        improvedCode,
                        List.of()
                )
        );
    }
}
