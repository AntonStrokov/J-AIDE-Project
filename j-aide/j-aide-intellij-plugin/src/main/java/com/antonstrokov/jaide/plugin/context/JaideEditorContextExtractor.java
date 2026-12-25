package com.antonstrokov.jaide.plugin.context;

import com.antonstrokov.jaide.plugin.language.JaideLanguageResolver;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleUtilCore;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;

public class JaideEditorContextExtractor {

    private static final int ONE_BASED_LINE_OFFSET = 1;
    private static final int EXCLUSIVE_END_OFFSET = 1;

    private final JaideLanguageResolver languageResolver = new JaideLanguageResolver();

    public JaideEditorContext extract(AnActionEvent event) {
        final Editor editor = event.getData(CommonDataKeys.EDITOR);
        if (editor == null) {
            return null;
        }

        final VirtualFile virtualFile = event.getData(CommonDataKeys.VIRTUAL_FILE);
        final Project project = event.getProject();
        final String fileName = virtualFile == null ? null : virtualFile.getName();
        final String sourceLanguage = resolveSourceLanguage(event, fileName);
        final String projectName = project == null ? null : project.getName();
        final String moduleName = resolveModuleName(virtualFile, project);

        return extractSelectedContext(editor, fileName, sourceLanguage, projectName, moduleName);
    }

    private String resolveSourceLanguage(AnActionEvent event, String fileName) {
        final PsiFile psiFile = event.getData(CommonDataKeys.PSI_FILE);
        return languageResolver.resolve(psiFile == null ? null : psiFile.getLanguage().getID(), fileName);
    }

    private static String resolveModuleName(VirtualFile virtualFile, Project project) {
        if (virtualFile == null || project == null) {
            return null;
        }

        final Module module = ModuleUtilCore.findModuleForFile(virtualFile, project);
        return module == null ? null : module.getName();
    }

    private static JaideEditorContext extractSelectedContext(
            Editor editor,
            String fileName,
            String sourceLanguage,
            String projectName,
            String moduleName
    ) {
        final SelectionModel selectionModel = editor.getSelectionModel();
        final String selectedText = selectionModel.getSelectedText();
        if (selectedText == null || selectedText.isBlank()) {
            return null;
        }

        final int selectionStart = selectionModel.getSelectionStart();
        final int selectionEnd = selectionModel.getSelectionEnd();
        final Document document = editor.getDocument();
        final int lineStart = document.getLineNumber(selectionStart) + ONE_BASED_LINE_OFFSET;
        final int lineEnd = document.getLineNumber(selectionEnd - EXCLUSIVE_END_OFFSET) + ONE_BASED_LINE_OFFSET;
        final String ideVersion = ApplicationInfo.getInstance().getFullVersion();

        return new JaideEditorContext(
                selectedText, fileName, sourceLanguage, lineStart, lineEnd,
                selectionStart, selectionEnd, projectName, moduleName, ideVersion, document
        );
    }
}
