package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.notification.JaideNotificationService;
import com.antonstrokov.jaide.plugin.state.JaideImprovementState;
import com.antonstrokov.jaide.plugin.state.JaideLastImprovement;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;

public class JaideApplyImprovementService {

    private static final Logger LOG = Logger.getInstance(JaideApplyImprovementService.class);
    private static final String APPLY_STARTED_LOG = "Apply latest improvement started";
    private static final String IMPROVEMENT_LOADED_LOG = """
            Latest improvement loaded, fileName=%s, projectName=%s, moduleName=%s, \
            originalCodeLength=%s, improvedCodeLength=%s, selectionStart=%s, selectionEnd=%s\
            """;
    private static final String DOCUMENT_UNAVAILABLE_LOG = "Apply stopped: original document is null";
    private static final String INVALID_SELECTION_LOG = """
            Apply stopped: invalid selection range, documentLength=%s, selectionStart=%s, selectionEnd=%s\
            """;
    private static final String CODE_CHANGED_LOG =
            "Apply stopped: original selected code has changed since improvement was generated";
    private static final String REPLACING_TEXT_LOG = "Apply safety checks passed, replacing document text";
    private static final String DOCUMENT_REPLACED_LOG = "Document text replaced, opening original file";
    private static final String STATE_CLEARED_LOG = "Latest improvement state cleared";
    private static final String APPLY_FINISHED_LOG = "Apply latest improvement finished successfully";

    private final JaideNotificationService notificationService = new JaideNotificationService();

    public boolean applyLatestImprovement(Project project) {
        LOG.info(APPLY_STARTED_LOG);

        if (project == null) {
            notificationService.showWarning(null, JaideNotificationMessages.NO_ACTIVE_PROJECT_FOUND);
            return false;
        }
        if (project.isDisposed()) {
            return false;
        }

        final JaideImprovementState state = JaideImprovementState.getInstance(project);
        final JaideLastImprovement improvement = state.getLatestImprovement();
        if (improvement == null) {
            notificationService.showWarning(project, JaideNotificationMessages.NO_IMPROVEMENT_TO_APPLY);
            return false;
        }

        final Document document = improvement.document();
        logLoadedImprovement(improvement);
        if (!canApplyImprovement(project, document, improvement)) {
            return false;
        }

        applyImprovement(project, document, improvement, state);
        return true;
    }

    private static void logLoadedImprovement(JaideLastImprovement improvement) {
        LOG.info(IMPROVEMENT_LOADED_LOG.formatted(
                improvement.fileName(), improvement.projectName(), improvement.moduleName(),
                getLength(improvement.originalCode()), getLength(improvement.improvedCode()),
                improvement.selectionStart(), improvement.selectionEnd()
        ));
    }

    private boolean canApplyImprovement(Project project, Document document, JaideLastImprovement improvement) {
        if (document == null) {
            LOG.warn(DOCUMENT_UNAVAILABLE_LOG);
            notificationService.showWarning(project, JaideNotificationMessages.ORIGINAL_DOCUMENT_UNAVAILABLE);
            return false;
        }

        if (!isValidSelectionRange(document, improvement)) {
            LOG.warn(INVALID_SELECTION_LOG.formatted(
                    document.getTextLength(), improvement.selectionStart(), improvement.selectionEnd()
            ));
            notificationService.showWarning(project, JaideNotificationMessages.ORIGINAL_SELECTION_RANGE_INVALID);
            return false;
        }

        if (!isOriginalCodeStillPresent(document, improvement)) {
            LOG.warn(CODE_CHANGED_LOG);
            notificationService.showWarning(project, JaideNotificationMessages.SELECTED_CODE_CHANGED_SINCE_IMPROVEMENT);
            return false;
        }

        return true;
    }

    private void applyImprovement(
            Project project,
            Document document,
            JaideLastImprovement improvement,
            JaideImprovementState state
    ) {
        LOG.info(REPLACING_TEXT_LOG);
        WriteCommandAction.runWriteCommandAction(project, () -> document.replaceString(
                improvement.selectionStart(), improvement.selectionEnd(), improvement.improvedCode()
        ));

        LOG.info(DOCUMENT_REPLACED_LOG);
        openOriginalFile(project, document);

        state.clear();
        LOG.info(STATE_CLEARED_LOG);
        notificationService.showInfo(project, JaideNotificationMessages.IMPROVEMENT_APPLIED);
        LOG.info(APPLY_FINISHED_LOG);
    }

    private static boolean isValidSelectionRange(Document document, JaideLastImprovement improvement) {
        final int selectionStart = improvement.selectionStart();
        final int selectionEnd = improvement.selectionEnd();
        final int documentLength = document.getTextLength();

        return selectionStart >= 0 && selectionEnd >= selectionStart && selectionEnd <= documentLength;
    }

    private static boolean isOriginalCodeStillPresent(Document document, JaideLastImprovement improvement) {
        final String currentText = document.getText().substring(
                improvement.selectionStart(), improvement.selectionEnd()
        );
        return currentText.equals(improvement.originalCode());
    }

    private static void openOriginalFile(Project project, Document document) {
        final VirtualFile virtualFile = FileDocumentManager.getInstance().getFile(document);
        if (virtualFile == null) {
            return;
        }

        FileEditorManager.getInstance(project).openFile(virtualFile, true, true);
    }

    private static int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
