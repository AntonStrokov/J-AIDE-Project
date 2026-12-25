package com.antonstrokov.jaide.plugin.ui.improve;

import com.antonstrokov.jaide.plugin.dto.improve.JaideImprovement;
import com.antonstrokov.jaide.plugin.service.JaideChangeVerificationResult;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import javax.swing.JLabel;
import javax.swing.JTextArea;
import java.awt.Component;
import java.awt.Container;
import java.util.List;

public class JaideImprovePreviewPanelTest extends BasePlatformTestCase {

    private static final String INITIAL_TEXT = "Initial";
    private static final String SUMMARY = "Summary";
    private static final String ORIGINAL_CODE = "class Example { void main() {} }";
    private static final String CHANGE_DESCRIPTION = "Method main renamed to executeProgram";
    private static final String NO_RISK = "none";
    private static final String HIGH_CONFIDENCE = "high";
    private static final String SEMANTIC_WARNING = "Structured change claims do not match the generated code.";

    public void testShouldShowSemanticWarningForInconsistentImprovement() {
        final JaideImprovePreviewPanel panel =
                new JaideImprovePreviewPanel(
                        getProject(),
                        INITIAL_TEXT
                );

        final JaideImprovement improvement =
                new JaideImprovement(
                        SUMMARY,
                        ORIGINAL_CODE,
                        List.of(CHANGE_DESCRIPTION),
                        null,
                        NO_RISK,
                        HIGH_CONFIDENCE
                );

        panel.updateImprovement(
                improvement,
                ORIGINAL_CODE,
                JaideChangeVerificationResult.INCONSISTENT
        );

        assertTrue(
                containsText(
                        panel,
                        SEMANTIC_WARNING
                )
        );
    }

    private boolean containsText(
            Component component,
            String expectedText
    ) {
        if (component instanceof JLabel label &&
                expectedText.equals(label.getText())) {
            return true;
        }

        if (component instanceof JTextArea textArea &&
                expectedText.equals(textArea.getText())) {
            return true;
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsText(child, expectedText)) {
                    return true;
                }
            }
        }

        return false;
    }

    public void testShouldNotShowSemanticWarningWhenImprovementIsNotVerifiable() {
        final JaideImprovePreviewPanel panel =
                new JaideImprovePreviewPanel(
                        getProject(),
                        INITIAL_TEXT
                );

        final JaideImprovement improvement =
                new JaideImprovement(
                        SUMMARY,
                        "class Example { void executeProgram() {} }",
                        List.of(CHANGE_DESCRIPTION),
                        null,
                        NO_RISK,
                        HIGH_CONFIDENCE
                );

        panel.updateImprovement(
                improvement,
                ORIGINAL_CODE,
                JaideChangeVerificationResult.NOT_VERIFIABLE
        );

        assertFalse(
                containsText(
                        panel,
                        SEMANTIC_WARNING
                )
        );
    }
}
