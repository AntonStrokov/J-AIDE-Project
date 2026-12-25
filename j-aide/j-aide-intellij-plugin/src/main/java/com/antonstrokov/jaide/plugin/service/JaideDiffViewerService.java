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
    private static final JaideToolWindowService TOOL_WINDOW_SERVICE = new JaideToolWindowService();

    private static final String ORIGINAL_DIFF_LABEL = "Original";
    private static final String IMPROVED_DIFF_LABEL = "Improved";
    private static final String DIFF_TITLE_TEMPLATE = "%s: %s";
    private static final String DIFF_STARTED_LOG = """
            Show improve diff started, fileName=%s, originalCodeLength=%s, improvedCodeLength=%s\
            """;
    private static final String PROJECT_UNAVAILABLE_LOG = "Show improve diff stopped: project is null";
    private static final String ORIGINAL_CODE_UNAVAILABLE_LOG = "Show improve diff stopped: original code is null";
    private static final String IMPROVED_CODE_UNAVAILABLE_LOG = "Show improve diff stopped: improved code is null";
    private static final String CREATING_DIFF_LOG = "Creating improve diff request on EDT";
    private static final String OPENING_DIFF_LOG = "Opening improve diff dialog, title=%s";
    private static final String DIFF_CLOSED_LOG = "Improve diff dialog closed";

    public void showImproveDiff(Project project, String originalCode, String improvedCode, String fileName) {
        LOG.info(DIFF_STARTED_LOG.formatted(fileName, getLength(originalCode), getLength(improvedCode)));

        if (project == null) {
            LOG.warn(PROJECT_UNAVAILABLE_LOG);
            return;
        }
        if (originalCode == null) {
            LOG.warn(ORIGINAL_CODE_UNAVAILABLE_LOG);
            return;
        }
        if (improvedCode == null) {
            LOG.warn(IMPROVED_CODE_UNAVAILABLE_LOG);
            return;
        }

        ApplicationManager.getApplication().invokeLater(() ->
                showDiffOnEdt(project, originalCode, improvedCode, fileName));
    }

    private static void showDiffOnEdt(Project project, String originalCode, String improvedCode, String fileName) {
        LOG.info(CREATING_DIFF_LOG);
        final DiffContentFactory contentFactory = DiffContentFactory.getInstance();
        final DiffContent originalContent = contentFactory.create(project, originalCode);
        final DiffContent improvedContent = contentFactory.create(project, improvedCode);
        final String title = buildTitle(fileName);
        final SimpleDiffRequest request = new SimpleDiffRequest(
                title, originalContent, improvedContent, ORIGINAL_DIFF_LABEL, IMPROVED_DIFF_LABEL
        );

        LOG.info(OPENING_DIFF_LOG.formatted(title));
        final JaideDiffDialog dialog = new JaideDiffDialog(project, request, APPLY_IMPROVEMENT_SERVICE);
        dialog.show();

        if (dialog.getExitCode() == DialogWrapper.CANCEL_EXIT_CODE) {
            TOOL_WINDOW_SERVICE.open(project);
        }
        LOG.info(DIFF_CLOSED_LOG);
    }

    private static String buildTitle(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return JaideUiLabels.IMPROVE_DIFF_TITLE;
        }
        return DIFF_TITLE_TEMPLATE.formatted(JaideUiLabels.IMPROVE_DIFF_TITLE, fileName);
    }

    private static int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
