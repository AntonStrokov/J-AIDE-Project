package com.antonstrokov.jaide.plugin.ui.diff;

import com.antonstrokov.jaide.plugin.config.JaidePreviewLayout;
import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.antonstrokov.jaide.plugin.service.JaideApplyImprovementService;
import com.antonstrokov.jaide.plugin.ui.JaideActionButtonFactory;
import com.intellij.diff.DiffManager;
import com.intellij.diff.DiffRequestPanel;
import com.intellij.diff.requests.DiffRequest;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

public class JaideDiffDialog extends DialogWrapper {

    private final Project project;
    private final DiffRequest diffRequest;
    private final JaideApplyImprovementService applyImprovementService;

    public JaideDiffDialog(
            @NotNull Project project,
            @NotNull DiffRequest diffRequest,
            @NotNull JaideApplyImprovementService applyImprovementService
    ) {
        super(project, true);
        this.project = project;
        this.diffRequest = diffRequest;
        this.applyImprovementService = applyImprovementService;

        setTitle(JaideUiLabels.IMPROVE_DIFF_TITLE);
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        final DiffRequestPanel diffRequestPanel = DiffManager.getInstance().createRequestPanel(
                project,
                getDisposable(),
                getWindow()
        );

        diffRequestPanel.setRequest(diffRequest);

        final JPanel panel = new JPanel(new BorderLayout());
        panel.add(diffRequestPanel.getComponent(), BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(
                JaidePreviewLayout.DIFF_DIALOG_WIDTH,
                JaidePreviewLayout.DIFF_DIALOG_HEIGHT
        ));

        return panel;
    }

    @Override
    protected @Nullable JComponent createSouthPanel() {
        final JButton applyButton = JaideActionButtonFactory.create(
                JaideUiLabels.APPLY_IMPROVEMENT_BUTTON
        );
        applyButton.addActionListener(event -> {
            final boolean applied =
                    applyImprovementService.applyLatestImprovement(project);

            if (applied) {
                close(OK_EXIT_CODE);
            }
        });

        final JButton closeButton = JaideActionButtonFactory.create(
                JaideUiLabels.CLOSE_BUTTON
        );
        closeButton.addActionListener(event -> close(CANCEL_EXIT_CODE));

        final JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panel.add(applyButton);
        panel.add(closeButton);

        return panel;
    }
}
