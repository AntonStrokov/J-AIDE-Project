package com.antonstrokov.jaide.plugin.context;

import com.antonstrokov.jaide.plugin.language.JaideLanguageResolver;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleUtilCore;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;

public class JaideEditorContextExtractor {
    private final JaideLanguageResolver languageResolver = new JaideLanguageResolver();

    public JaideEditorContext extract(AnActionEvent e) {
        final Editor editor = e.getData(CommonDataKeys.EDITOR);

        if (editor == null) {
            return null;
        }

        final VirtualFile virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE);
        final Project project = e.getProject();

        final String fileName = virtualFile == null ? null : virtualFile.getName();

        final PsiFile psiFile = e.getData(CommonDataKeys.PSI_FILE);
        final String sourceLanguage = languageResolver.resolve(
                psiFile == null ? null : psiFile.getLanguage().getID(),
                fileName
        );

        final String projectName = project == null ? null : project.getName();

        final Module module = virtualFile == null || project == null
                ? null
                : ModuleUtilCore.findModuleForFile(virtualFile, project);

        final String moduleName = module == null ? null : module.getName();

        final SelectionModel selectionModel = editor.getSelectionModel();
        final String selectedText = selectionModel.getSelectedText();

        if (selectedText == null || selectedText.isBlank()) {
            return null;
        }

        final int selectionStart = selectionModel.getSelectionStart();
        final int selectionEnd = selectionModel.getSelectionEnd();

        final int lineStart = editor.getDocument().getLineNumber(selectionStart) + 1;
        final int lineEnd = editor.getDocument().getLineNumber(selectionEnd - 1) + 1;

        final String ideVersion = ApplicationInfo.getInstance().getFullVersion();

        return new JaideEditorContext(
                selectedText,
                fileName,
                sourceLanguage,
                lineStart,
                lineEnd,
                selectionStart,
                selectionEnd,
                projectName,
                moduleName,
                ideVersion,
                editor.getDocument()
        );
    }
}
