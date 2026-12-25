package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveChangeFact;
import com.intellij.ide.highlighter.JavaFileType;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiParameter;
import com.intellij.psi.util.PsiTreeUtil;

import java.util.List;
import java.util.Objects;

public class JaideImprovementSemanticValidationService {

    private static final String RENAME_OPERATION = "rename";
    private static final String METHOD_SYMBOL_KIND = "method";
    private static final String ORIGINAL_FILE_NAME = "Original.java";
    private static final String IMPROVED_FILE_NAME = "Improved.java";
    private static final int SINGLE_MATCH_COUNT = 1;
    private static final int NO_MATCH_COUNT = 0;
    private static final int FIRST_MATCH_INDEX = 0;

    public JaideChangeVerificationResult verifyJavaChangeFacts(
            Project project,
            String originalCode,
            String improvedCode,
            List<JaideImproveChangeFact> changeFacts
    ) {
        if (changeFacts == null || changeFacts.isEmpty()) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        boolean hasNotVerifiableFact = false;

        for (final JaideImproveChangeFact changeFact : changeFacts) {
            if (!isSupportedRename(changeFact)) {
                hasNotVerifiableFact = true;
                continue;
            }

            final JaideChangeVerificationResult result = verifyJavaMethodRename(
                    project, originalCode, improvedCode, changeFact.before(), changeFact.after()
            );

            if (result == JaideChangeVerificationResult.INCONSISTENT) {
                return JaideChangeVerificationResult.INCONSISTENT;
            }
            if (result == JaideChangeVerificationResult.NOT_VERIFIABLE) {
                hasNotVerifiableFact = true;
            }
        }

        return hasNotVerifiableFact ?
                JaideChangeVerificationResult.NOT_VERIFIABLE :
                JaideChangeVerificationResult.CONSISTENT;
    }

    private static boolean isSupportedRename(JaideImproveChangeFact changeFact) {
        return changeFact != null && RENAME_OPERATION.equals(changeFact.operation()) &&
                METHOD_SYMBOL_KIND.equals(changeFact.symbolKind());
    }

    public JaideChangeVerificationResult verifyJavaMethodRename(
            Project project,
            String originalCode,
            String improvedCode,
            String before,
            String after
    ) {
        if (project == null || isMissingText(originalCode) || isMissingText(improvedCode) ||
                isMissingText(before) || isMissingText(after) || Objects.equals(before, after)) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        return ReadAction.compute(() -> verifyInsideReadAction(project, originalCode, improvedCode, before, after));
    }

    private static boolean isMissingText(String value) {
        return value == null || value.isBlank();
    }

    private JaideChangeVerificationResult verifyInsideReadAction(
            Project project,
            String originalCode,
            String improvedCode,
            String before,
            String after
    ) {
        final PsiJavaFile originalFile = createJavaFile(project, ORIGINAL_FILE_NAME, originalCode);
        final PsiJavaFile improvedFile = createJavaFile(project, IMPROVED_FILE_NAME, improvedCode);

        if (originalFile == null || improvedFile == null ||
                hasSyntaxErrors(originalFile) || hasSyntaxErrors(improvedFile)) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        final PsiClass[] originalClasses = originalFile.getClasses();
        final PsiClass[] improvedClasses = improvedFile.getClasses();
        if (originalClasses.length != SINGLE_MATCH_COUNT || improvedClasses.length != SINGLE_MATCH_COUNT) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        final PsiClass originalClass = originalClasses[FIRST_MATCH_INDEX];
        final PsiClass improvedClass = improvedClasses[FIRST_MATCH_INDEX];
        if (!Objects.equals(originalClass.getName(), improvedClass.getName())) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        return verifyMethodCandidates(originalClass, improvedClass, before, after);
    }

    private JaideChangeVerificationResult verifyMethodCandidates(
            PsiClass originalClass,
            PsiClass improvedClass,
            String before,
            String after
    ) {
        final MethodCandidates original = findMethodCandidates(originalClass, before, after);
        final MethodCandidates improved = findMethodCandidates(improvedClass, before, after);

        if (original.hasOnlyBefore() && improved.hasOnlyBefore()) {
            return JaideChangeVerificationResult.INCONSISTENT;
        }
        if (!original.hasOnlyBefore() || !improved.hasOnlyAfter()) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }
        if (!hasSameMethodShape(original.before()[FIRST_MATCH_INDEX], improved.after()[FIRST_MATCH_INDEX])) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        return JaideChangeVerificationResult.CONSISTENT;
    }

    private static MethodCandidates findMethodCandidates(PsiClass psiClass, String before, String after) {
        return new MethodCandidates(
                psiClass.findMethodsByName(before, false),
                psiClass.findMethodsByName(after, false)
        );
    }

    private static PsiJavaFile createJavaFile(Project project, String fileName, String code) {
        final PsiFile psiFile = PsiFileFactory.getInstance(project)
                .createFileFromText(fileName, JavaFileType.INSTANCE, code);

        if (psiFile instanceof PsiJavaFile psiJavaFile) {
            return psiJavaFile;
        }
        return null;
    }

    private static boolean hasSyntaxErrors(PsiJavaFile psiJavaFile) {
        return PsiTreeUtil.findChildOfType(psiJavaFile, PsiErrorElement.class) != null;
    }

    private static boolean hasSameMethodShape(PsiMethod originalMethod, PsiMethod improvedMethod) {
        if (originalMethod.isConstructor() || improvedMethod.isConstructor()) {
            return false;
        }
        if (!Objects.equals(originalMethod.getReturnType(), improvedMethod.getReturnType())) {
            return false;
        }

        final PsiParameter[] originalParameters = originalMethod.getParameterList().getParameters();
        final PsiParameter[] improvedParameters = improvedMethod.getParameterList().getParameters();
        if (originalParameters.length != improvedParameters.length) {
            return false;
        }

        for (int i = 0; i < originalParameters.length; i++) {
            if (!Objects.equals(originalParameters[i].getType(), improvedParameters[i].getType())) {
                return false;
            }
        }
        return true;
    }

    private record MethodCandidates(PsiMethod[] before, PsiMethod[] after) {

        private boolean hasOnlyBefore() {
            return before.length == SINGLE_MATCH_COUNT && after.length == NO_MATCH_COUNT;
        }

        private boolean hasOnlyAfter() {
            return before.length == NO_MATCH_COUNT && after.length == SINGLE_MATCH_COUNT;
        }
    }
}
