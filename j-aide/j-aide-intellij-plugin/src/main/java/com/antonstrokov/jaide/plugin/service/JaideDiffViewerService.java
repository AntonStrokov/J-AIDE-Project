package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowService;
import com.antonstrokov.jaide.plugin.ui.diff.JaideDiffDialog;
import com.intellij.diff.DiffContentFactory;
import com.intellij.diff.contents.DiffContent;
import com.intellij.diff.requests.SimpleDiffRequest;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;

public class JaideDiffViewerService {
    private static final Logger LOG = Logger.getInstance(JaideDiffViewerService.class);

    private static final JaideApplyImprovementService APPLY_IMPROVEMENT_SERVICE = new JaideApplyImprovementService();
    private static final JaideToolWindowService TOOL_WINDOW_SERVICE =
            new JaideToolWindowService();

    public void showImproveDiff(
            Project project,
            String originalCode,
            String improvedCode,
            String fileName
    ) {
        LOG.info("Show improve diff started, fileName=" + fileName +
                ", originalCodeLength=" + getLength(originalCode) +
                ", improvedCodeLength=" + getLength(improvedCode));

        if (project == null) {
            LOG.warn("Show improve diff stopped: project is null");
            return;
        }

        if (originalCode == null) {
            LOG.warn("Show improve diff stopped: original code is null");
            return;
        }

        if (improvedCode == null) {
            LOG.warn("Show improve diff stopped: improved code is null");
            return;
        }

        ApplicationManager.getApplication().invokeLater(() -> {
            LOG.info("Creating improve diff request on EDT");

            final DiffContentFactory contentFactory = DiffContentFactory.getInstance();

            final DiffContent originalContent = contentFactory.create(project, originalCode);
            final DiffContent improvedContent = contentFactory.create(project, improvedCode);

            final SimpleDiffRequest request = new SimpleDiffRequest(
                    buildTitle(fileName),
                    originalContent,
                    improvedContent,
                    "Original",
                    "Improved"
            );

            LOG.info("Opening improve diff dialog, title=" + buildTitle(fileName));

            final JaideDiffDialog dialog = new JaideDiffDialog(
                    project,
                    request,
                    APPLY_IMPROVEMENT_SERVICE
            );

            dialog.show();

            if (dialog.getExitCode() == DialogWrapper.CANCEL_EXIT_CODE) {
                TOOL_WINDOW_SERVICE.open(project);
            }

            LOG.info("Improve diff dialog closed");
        });
    }

    private String buildTitle(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return JaideUiLabels.IMPROVE_DIFF_TITLE;
        }

        return JaideUiLabels.IMPROVE_DIFF_TITLE + ": " + fileName;
    }

    private int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
