package com.antonstrokov.jaide.plugin.ui;

import com.antonstrokov.jaide.plugin.ui.error.JaideErrorExplanationPreviewPanel;
import com.antonstrokov.jaide.plugin.ui.explain.JaideExplanationPreviewPanel;
import com.antonstrokov.jaide.plugin.ui.health.JaideAiHealthPreviewPanel;
import com.antonstrokov.jaide.plugin.ui.improve.JaideImprovePreviewPanel;
import com.antonstrokov.jaide.plugin.ui.tests.JaideTestGenerationPreviewPanel;
import com.intellij.openapi.project.Project;

import javax.swing.JPanel;
import java.awt.BorderLayout;

final class JaideToolWindowPreviewFactory {

    private static final String INITIAL_PREVIEW_TEXT = "";

    private JaideToolWindowPreviewFactory() {
    }

    static JPanel create(
            Project project,
            JaideToolWindowController controller,
            Runnable startWithCodeAction
    ) {
        final JPanel previewContainer = new JPanel(new BorderLayout());
        final JaideEmptyStatePanel emptyStatePanel = new JaideEmptyStatePanel(startWithCodeAction);
        final JaideImprovePreviewPanel improvePreviewPanel =
                new JaideImprovePreviewPanel(project, INITIAL_PREVIEW_TEXT);
        final JaideExplanationPreviewPanel explanationPreviewPanel =
                new JaideExplanationPreviewPanel(INITIAL_PREVIEW_TEXT);
        final JaideErrorExplanationPreviewPanel errorExplanationPreviewPanel =
                new JaideErrorExplanationPreviewPanel();
        final JaideTestGenerationPreviewPanel testGenerationPreviewPanel =
                new JaideTestGenerationPreviewPanel(project);
        final JaideAiHealthPreviewPanel aiHealthPreviewPanel = new JaideAiHealthPreviewPanel();

        previewContainer.add(emptyStatePanel, BorderLayout.CENTER);
        controller.bindPreviewControls(
                previewContainer,
                improvePreviewPanel,
                explanationPreviewPanel,
                errorExplanationPreviewPanel,
                testGenerationPreviewPanel,
                aiHealthPreviewPanel
        );

        return previewContainer;
    }
}
