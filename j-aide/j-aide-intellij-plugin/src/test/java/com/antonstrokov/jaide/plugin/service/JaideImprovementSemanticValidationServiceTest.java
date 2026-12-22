package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveChangeFact;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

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
                        "main",
                        "executeProgram"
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
                        "main",
                        "executeProgram"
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
                        "main",
                        "executeProgram"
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
                                        "rename",
                                        "method",
                                        "main",
                                        "executeProgram"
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
                                        "rename",
                                        "method",
                                        "main",
                                        "executeProgram"
                                ),
                                new JaideImproveChangeFact(
                                        "rename",
                                        "method",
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
                                        "rename",
                                        "method",
                                        "main",
                                        "executeProgram"
                                ),
                                new JaideImproveChangeFact(
                                        "rename",
                                        "method",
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
                                        "method",
                                        "main",
                                        "executeProgram"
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
