package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.context.JaideEditorContext;
import com.antonstrokov.jaide.plugin.context.JaideEditorContextExtractor;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInput;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInputSource;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;

import java.awt.datatransfer.DataFlavor;

public class JaideRuntimeErrorInputExtractor {

    private static final Logger LOG = Logger.getInstance(JaideRuntimeErrorInputExtractor.class);
    private static final String SELECTION_INPUT_LOG = """
            Runtime error input extracted from editor selection, fileName=%s, \
            textLength=%s, lineStart=%s, lineEnd=%s\
            """;
    private static final String CLIPBOARD_INPUT_LOG = "Runtime error input extracted from clipboard, textLength=%s";
    private static final String INPUT_NOT_FOUND_LOG =
            "Runtime error input was not found: no editor selection and clipboard is empty";
    private static final String CLIPBOARD_READ_ERROR_LOG = "Cannot read clipboard text: %s";

    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();

    public JaideRuntimeErrorInput extract(AnActionEvent event) {
        final JaideEditorContext context = contextExtractor.extract(event);
        if (context != null) {
            return extractFromSelection(event, context);
        }

        return extractFromClipboard(event);
    }

    private static JaideRuntimeErrorInput extractFromSelection(AnActionEvent event, JaideEditorContext context) {
        LOG.info(SELECTION_INPUT_LOG.formatted(
                context.fileName(), context.selectedCode().length(), context.lineStart(), context.lineEnd()
        ));
        final JaideRuntimeErrorInputSource source = event.getData(CommonDataKeys.PSI_FILE) == null ?
                JaideRuntimeErrorInputSource.CONSOLE_SELECTION :
                JaideRuntimeErrorInputSource.EDITOR_SELECTION;

        return new JaideRuntimeErrorInput(
                context.selectedCode(), context.fileName(), context.lineStart(), context.lineEnd(),
                context.projectName(), context.ideVersion(), context.moduleName(), source
        );
    }

    private static JaideRuntimeErrorInput extractFromClipboard(AnActionEvent event) {
        final String clipboardText = getClipboardText();
        if (clipboardText == null || clipboardText.isBlank()) {
            LOG.warn(INPUT_NOT_FOUND_LOG);
            return null;
        }

        final Project project = event.getProject();
        LOG.info(CLIPBOARD_INPUT_LOG.formatted(clipboardText.length()));

        return new JaideRuntimeErrorInput(
                clipboardText,
                null,
                null,
                null,
                project == null ? null : project.getName(),
                ApplicationInfo.getInstance().getFullVersion(),
                null,
                JaideRuntimeErrorInputSource.CLIPBOARD
        );
    }

    private static String getClipboardText() {
        try {
            final Object clipboardContent = CopyPasteManager.getInstance().getContents(DataFlavor.stringFlavor);

            if (clipboardContent instanceof String text) {
                return text;
            }
            return null;
        } catch (Exception ex) {
            LOG.warn(CLIPBOARD_READ_ERROR_LOG.formatted(ex.getMessage()), ex);
            return null;
        }
    }
}
