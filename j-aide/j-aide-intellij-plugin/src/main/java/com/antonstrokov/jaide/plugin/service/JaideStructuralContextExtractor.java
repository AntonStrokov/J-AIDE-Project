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

    private static final String EMPTY_CONTEXT = "";
    private static final int NON_WHITESPACE_OFFSET_NOT_FOUND = -1;
    private static final String PACKAGE_LINE_TEMPLATE = "package %s\n";
    private static final String CLASS_CONTEXT_TEMPLATE = "%s%s %s";
    private static final String METHOD_CONTEXT_TEMPLATE = "%s\n%s%s(%s)";
    private static final String RETURN_TYPE_TEMPLATE = "%s ";
    private static final String PARAMETER_TEMPLATE = "%s %s";
    private static final String PARAMETER_SEPARATOR = ", ";
    private static final String ANNOTATION_KIND = "@interface";
    private static final String INTERFACE_KIND = "interface";
    private static final String ENUM_KIND = "enum";
    private static final String RECORD_KIND = "record";
    private static final String CLASS_KIND = "class";

    public String extract(
            Project project,
            Document document,
            int selectionStart,
            int selectionEnd
    ) {
        final PsiDocumentManager psiDocumentManager = PsiDocumentManager.getInstance(project);

        return psiDocumentManager.commitAndRunReadAction(() ->
                extractInsideReadAction(project, document, selectionStart, selectionEnd)
        );
    }

    private String extractInsideReadAction(
            Project project,
            Document document,
            int selectionStart,
            int selectionEnd
    ) {
        if (selectionStart < 0 || selectionEnd <= selectionStart || selectionEnd > document.getTextLength()) {
            return EMPTY_CONTEXT;
        }

        final int lookupOffset = findFirstNonWhitespaceOffset(document, selectionStart, selectionEnd);
        if (lookupOffset < 0) {
            return EMPTY_CONTEXT;
        }

        final PsiDocumentManager psiDocumentManager = PsiDocumentManager.getInstance(project);
        final PsiFile psiFile = psiDocumentManager.getPsiFile(document);
        if (psiFile == null) {
            return EMPTY_CONTEXT;
        }

        return extractFromPsiFile(psiFile, lookupOffset);
    }

    private String extractFromPsiFile(PsiFile psiFile, int lookupOffset) {
        final UFile uFile = UastContextKt.toUElement(psiFile, UFile.class);
        final PsiElement elementAtSelectionStart = psiFile.findElementAt(lookupOffset);

        if (uFile == null || elementAtSelectionStart == null) {
            return EMPTY_CONTEXT;
        }

        final UMethod uMethod = UastContextKt.getUastParentOfType(elementAtSelectionStart, UMethod.class);
        final UClass uClass = uMethod != null ?
                findEnclosingClass(uMethod) :
                UastContextKt.getUastParentOfType(elementAtSelectionStart, UClass.class);

        if (uClass == null) {
            return EMPTY_CONTEXT;
        }

        return formatStructuralContext(uFile, uClass, uMethod);
    }

    private int findFirstNonWhitespaceOffset(Document document, int selectionStart, int selectionEnd) {
        final CharSequence chars = document.getCharsSequence();

        for (int offset = selectionStart; offset < selectionEnd; offset++) {
            if (!Character.isWhitespace(chars.charAt(offset))) {
                return offset;
            }
        }

        return NON_WHITESPACE_OFFSET_NOT_FOUND;
    }

    private String formatStructuralContext(UFile uFile, UClass uClass, UMethod uMethod) {
        final String packageName = uFile.getPackageName();
        final String packageLine = packageName.isBlank() ?
                "" : PACKAGE_LINE_TEMPLATE.formatted(packageName);
        final String classContext = CLASS_CONTEXT_TEMPLATE.formatted(
                packageLine, resolveClassKind(uClass), uClass.getName()
        );

        if (uMethod == null) {
            return classContext;
        }

        final String parameters = uMethod.getUastParameters()
                .stream()
                .map(this::formatParameter)
                .collect(Collectors.joining(PARAMETER_SEPARATOR));
        final String returnType = uMethod.getReturnType() == null ?
                "" : RETURN_TYPE_TEMPLATE.formatted(uMethod.getReturnType().getPresentableText());

        return METHOD_CONTEXT_TEMPLATE.formatted(classContext, returnType, uMethod.getName(), parameters);
    }

    private String formatParameter(UParameter parameter) {
        return PARAMETER_TEMPLATE.formatted(parameter.getType().getPresentableText(), parameter.getName());
    }

    private String resolveClassKind(UClass uClass) {
        final PsiClass javaPsi = uClass.getJavaPsi();

        if (javaPsi.isAnnotationType()) {
            return ANNOTATION_KIND;
        }
        if (javaPsi.isInterface()) {
            return INTERFACE_KIND;
        }
        if (javaPsi.isEnum()) {
            return ENUM_KIND;
        }
        if (javaPsi.isRecord()) {
            return RECORD_KIND;
        }
        return CLASS_KIND;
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
