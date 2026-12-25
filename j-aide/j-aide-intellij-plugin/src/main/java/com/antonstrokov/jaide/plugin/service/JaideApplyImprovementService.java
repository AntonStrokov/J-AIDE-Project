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

    private final JaideNotificationService notificationService = new JaideNotificationService();

    public boolean applyLatestImprovement(Project project) {
        LOG.info("Apply latest improvement started");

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

        LOG.info("Latest improvement loaded, fileName=" + improvement.fileName() +
                ", projectName=" + improvement.projectName() +
                ", moduleName=" + improvement.moduleName() +
                ", originalCodeLength=" + getLength(improvement.originalCode()) +
                ", improvedCodeLength=" + getLength(improvement.improvedCode()) +
                ", selectionStart=" + improvement.selectionStart() +
                ", selectionEnd=" + improvement.selectionEnd());

        if (document == null) {
            LOG.warn("Apply stopped: original document is null");
            notificationService.showWarning(project, JaideNotificationMessages.ORIGINAL_DOCUMENT_UNAVAILABLE);
            return false;
        }

        if (!isValidSelectionRange(document, improvement)) {
            LOG.warn("Apply stopped: invalid selection range, documentLength=" + document.getTextLength() +
                    ", selectionStart=" + improvement.selectionStart() +
                    ", selectionEnd=" + improvement.selectionEnd());

            notificationService.showWarning(
                    project,
                    JaideNotificationMessages.ORIGINAL_SELECTION_RANGE_INVALID
            );
            return false;
        }

        if (!isOriginalCodeStillPresent(document, improvement)) {
            LOG.warn("Apply stopped: original selected code has changed since improvement was generated");

            notificationService.showWarning(
                    project,
                    JaideNotificationMessages.SELECTED_CODE_CHANGED_SINCE_IMPROVEMENT
            );
            return false;
        }

        LOG.info("Apply safety checks passed, replacing document text");

        WriteCommandAction.runWriteCommandAction(project, () -> document.replaceString(
                improvement.selectionStart(),
                improvement.selectionEnd(),
                improvement.improvedCode()
        ));

        LOG.info("Document text replaced, opening original file");

        openOriginalFile(project, document);

        state.clear();

        LOG.info("Latest improvement state cleared");

        notificationService.showInfo(
                project,
                JaideNotificationMessages.IMPROVEMENT_APPLIED
        );

        LOG.info("Apply latest improvement finished successfully");

        return true;
    }

    private boolean isValidSelectionRange(Document document, JaideLastImprovement improvement) {
        final int selectionStart = improvement.selectionStart();
        final int selectionEnd = improvement.selectionEnd();
        final int documentLength = document.getTextLength();

        return selectionStart >= 0 &&
                selectionEnd >= selectionStart &&
                selectionEnd <= documentLength;
    }

    private boolean isOriginalCodeStillPresent(Document document, JaideLastImprovement improvement) {
        final String currentText = document.getText().substring(
                improvement.selectionStart(),
                improvement.selectionEnd()
        );

        return currentText.equals(improvement.originalCode());
    }

    private void openOriginalFile(Project project, Document document) {
        final VirtualFile virtualFile = FileDocumentManager.getInstance().getFile(document);

        if (virtualFile == null) {
            return;
        }

        FileEditorManager.getInstance(project).openFile(
                virtualFile,
                true,
                true
        );
    }

    private int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
