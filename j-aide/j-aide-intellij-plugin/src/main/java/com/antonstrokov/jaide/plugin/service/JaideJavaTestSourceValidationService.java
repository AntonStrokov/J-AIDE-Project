package com.antonstrokov.jaide.plugin.service;

import com.intellij.ide.highlighter.JavaFileType;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.PsiJavaCodeReferenceElement;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.util.PsiTreeUtil;

import java.util.Objects;

public class JaideJavaTestSourceValidationService {

    private static final String GENERATED_TEST_FILE_NAME = "GeneratedTest.java";

    public boolean hasSyntaxErrors(Project project, String testCode) {
        if (testCode == null || testCode.isBlank()) {
            return false;
        }

        return ReadAction.compute(() -> {
            final PsiFile psiFile = createGeneratedTestFile(project, testCode);
            return PsiTreeUtil.findChildOfType(psiFile, PsiErrorElement.class) != null;
        });
    }

    public boolean hasTopLevelTypeDeclaration(Project project, String testCode) {
        if (testCode == null || testCode.isBlank()) {
            return false;
        }

        return ReadAction.compute(() -> {
            final PsiFile psiFile = createGeneratedTestFile(project, testCode);
            return psiFile instanceof PsiJavaFile psiJavaFile && psiJavaFile.getClasses().length > 0;
        });
    }

    public boolean hasSelectedClassReferenceErrors(
            Project project,
            Document sourceDocument,
            int selectionStart,
            String testCode
    ) {
        if (testCode == null || testCode.isBlank()) {
            return false;
        }

        final PsiDocumentManager psiDocumentManager = PsiDocumentManager.getInstance(project);

        return psiDocumentManager.commitAndRunReadAction(() -> {
            final PsiClass sourceClass = findSelectedSourceClass(psiDocumentManager, sourceDocument, selectionStart);
            if (sourceClass == null || sourceClass.getName() == null) {
                return false;
            }

            final PsiFile generatedFile = createGeneratedTestFile(project, testCode);
            return hasReferenceErrors(project, sourceClass, generatedFile);
        });
    }

    private static PsiFile createGeneratedTestFile(Project project, String testCode) {
        return PsiFileFactory.getInstance(project)
                .createFileFromText(GENERATED_TEST_FILE_NAME, JavaFileType.INSTANCE, testCode);
    }

    private static PsiClass findSelectedSourceClass(
            PsiDocumentManager psiDocumentManager,
            Document sourceDocument,
            int selectionStart
    ) {
        final PsiFile sourceFile = psiDocumentManager.getPsiFile(sourceDocument);
        if (sourceFile == null) {
            return null;
        }

        final PsiElement elementAtSelection = sourceFile.findElementAt(selectionStart);
        return PsiTreeUtil.getParentOfType(elementAtSelection, PsiClass.class);
    }

    private static boolean hasReferenceErrors(Project project, PsiClass sourceClass, PsiFile generatedFile) {
        return PsiTreeUtil.findChildrenOfType(generatedFile, PsiJavaCodeReferenceElement.class)
                .stream()
                .filter(reference -> Objects.equals(sourceClass.getName(), reference.getReferenceName()))
                .anyMatch(reference -> isInvalidReference(project, sourceClass, reference));
    }

    private static boolean isInvalidReference(
            Project project,
            PsiClass sourceClass,
            PsiJavaCodeReferenceElement reference
    ) {
        final PsiElement resolved = reference.resolve();
        return resolved == null || !PsiManager.getInstance(project).areElementsEquivalent(sourceClass, resolved);
    }
}
