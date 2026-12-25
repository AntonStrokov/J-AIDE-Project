package com.antonstrokov.jaide.plugin.service;

import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.uast.UClass;
import org.jetbrains.uast.UElement;
import org.jetbrains.uast.UFile;
import org.jetbrains.uast.UMethod;
import org.jetbrains.uast.UParameter;
import org.jetbrains.uast.UastContextKt;

import java.util.stream.Collectors;

public class JaideStructuralContextExtractor {

    public String extract(
            Project project,
            Document document,
            int selectionStart,
            int selectionEnd
    ) {
        final PsiDocumentManager psiDocumentManager =
                PsiDocumentManager.getInstance(project);

        return psiDocumentManager.commitAndRunReadAction(() ->
                extractInsideReadAction(
                        project,
                        document,
                        selectionStart,
                        selectionEnd
                )
        );
    }

    private String extractInsideReadAction(
            Project project,
            Document document,
            int selectionStart,
            int selectionEnd
    ) {
        if (selectionStart < 0 ||
                selectionEnd <= selectionStart ||
                selectionEnd > document.getTextLength()) {
            return "";
        }

        final int lookupOffset = findFirstNonWhitespaceOffset(
                document,
                selectionStart,
                selectionEnd
        );

        if (lookupOffset < 0) {
            return "";
        }

        final PsiDocumentManager psiDocumentManager =
                PsiDocumentManager.getInstance(project);

        final PsiFile psiFile = psiDocumentManager.getPsiFile(document);

        if (psiFile == null) {
            return "";
        }

        final UFile uFile = UastContextKt.toUElement(
                psiFile,
                UFile.class
        );

        final PsiElement elementAtSelectionStart =
                psiFile.findElementAt(lookupOffset);

        if (uFile == null || elementAtSelectionStart == null) {
            return "";
        }

        final UMethod uMethod = UastContextKt.getUastParentOfType(
                elementAtSelectionStart,
                UMethod.class
        );

        final UClass uClass;
        if (uMethod != null) {
            uClass = findEnclosingClass(uMethod);
        } else {
            uClass = UastContextKt.getUastParentOfType(
                    elementAtSelectionStart,
                    UClass.class
            );
        }

        if (uClass == null) {
            return "";
        }

        return formatStructuralContext(uFile, uClass, uMethod);
    }

    private int findFirstNonWhitespaceOffset(
            Document document,
            int selectionStart,
            int selectionEnd
    ) {
        final CharSequence chars = document.getCharsSequence();

        for (int offset = selectionStart; offset < selectionEnd; offset++) {
            if (!Character.isWhitespace(chars.charAt(offset))) {
                return offset;
            }
        }

        return -1;
    }

    private String formatStructuralContext(
            UFile uFile,
            UClass uClass,
            UMethod uMethod
    ) {
        final String packageName = uFile.getPackageName();
        final String packageLine = packageName.isBlank() ?
                "" :
                "package " + packageName + "\n";

        final String classContext = packageLine +
                resolveClassKind(uClass) +
                " " +
                uClass.getName();

        if (uMethod == null) {
            return classContext;
        }

        final String parameters = uMethod.getUastParameters()
                .stream()
                .map(this::formatParameter)
                .collect(Collectors.joining(", "));

        final String returnType = uMethod.getReturnType() == null ?
                "" :
                uMethod.getReturnType().getPresentableText() + " ";

        return classContext +
                "\n" +
                returnType +
                uMethod.getName() +
                "(" +
                parameters +
                ")";
    }

    private String formatParameter(UParameter parameter) {
        return parameter.getType().getPresentableText() +
                " " +
                parameter.getName();
    }

    private String resolveClassKind(UClass uClass) {
        final PsiClass javaPsi = uClass.getJavaPsi();

        if (javaPsi.isAnnotationType()) {
            return "@interface";
        }

        if (javaPsi.isInterface()) {
            return "interface";
        }

        if (javaPsi.isEnum()) {
            return "enum";
        }

        if (javaPsi.isRecord()) {
            return "record";
        }

        return "class";
    }

    private UClass findEnclosingClass(UMethod uMethod) {
        UElement parent = uMethod.getUastParent();

        while (parent != null) {
            if (parent instanceof UClass uClass) {
                return uClass;
            }

            parent = parent.getUastParent();
        }

        return null;
    }
}
