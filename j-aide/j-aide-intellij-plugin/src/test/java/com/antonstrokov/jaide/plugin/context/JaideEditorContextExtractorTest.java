package com.antonstrokov.jaide.plugin.context;

import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.EdtTestUtil;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.TEMP_DIRECTORY_PROPERTY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class JaideEditorContextExtractorTest
        extends LightJavaCodeInsightFixtureTestCase5 {

    private static final int VALUE_LINE_INDEX = 1;
    private static final int CLOSING_BRACE_LINE_INDEX = 2;
    private static final int EXPECTED_VALUE_LINE_NUMBER = 2;
    private static final int EXPECTED_CLOSING_BRACE_LINE_NUMBER = 3;

    private static final String SOURCE = """
            class Example {
                int value = 1;
            }
            """;

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldExcludeNextLineWhenSelectionEndsAtItsStart() {
        EdtTestUtil.runInEdtAndWait(() -> {
            final PsiFile psiFile = getFixture().configureByText(
                    JAVA_FILE_NAME,
                    SOURCE
            );
            final Editor editor = getFixture().getEditor();
            final Document document = editor.getDocument();

            final int selectionStart = document.getLineStartOffset(VALUE_LINE_INDEX);
            final int selectionEnd = document.getLineStartOffset(CLOSING_BRACE_LINE_INDEX);

            editor.getSelectionModel().setSelection(
                    selectionStart,
                    selectionEnd
            );

            final JaideEditorContext context = extractContext(editor, psiFile);

            assertNotNull(context);
            assertEquals("    int value = 1;\n", context.selectedCode());
            assertEquals(EXPECTED_VALUE_LINE_NUMBER, context.lineStart());
            assertEquals(EXPECTED_VALUE_LINE_NUMBER, context.lineEnd());
            assertEquals(selectionStart, context.selectionStart());
            assertEquals(selectionEnd, context.selectionEnd());
            assertSame(document, context.document());
        });
    }

    @Test
    void shouldKeepEndLineWhenSelectionEndsBeforeLineBreak() {
        EdtTestUtil.runInEdtAndWait(() -> {
            final PsiFile psiFile = getFixture().configureByText(
                    JAVA_FILE_NAME,
                    SOURCE
            );
            final Editor editor = getFixture().getEditor();
            final Document document = editor.getDocument();

            final int selectionStart = document.getLineStartOffset(VALUE_LINE_INDEX);
            final int selectionEnd = document.getLineEndOffset(VALUE_LINE_INDEX);

            editor.getSelectionModel().setSelection(
                    selectionStart,
                    selectionEnd
            );

            final JaideEditorContext context = extractContext(editor, psiFile);

            assertNotNull(context);
            assertEquals("    int value = 1;", context.selectedCode());
            assertEquals(EXPECTED_VALUE_LINE_NUMBER, context.lineStart());
            assertEquals(EXPECTED_VALUE_LINE_NUMBER, context.lineEnd());
        });
    }

    @Test
    void shouldIncludeNextLineWhenItsFirstCharacterIsSelected() {
        EdtTestUtil.runInEdtAndWait(() -> {
            final PsiFile psiFile = getFixture().configureByText(
                    JAVA_FILE_NAME,
                    SOURCE
            );
            final Editor editor = getFixture().getEditor();
            final Document document = editor.getDocument();

            final int selectionStart = document.getLineStartOffset(VALUE_LINE_INDEX);
            final int selectionEnd = document.getLineStartOffset(CLOSING_BRACE_LINE_INDEX) + 1;

            editor.getSelectionModel().setSelection(
                    selectionStart,
                    selectionEnd
            );

            final JaideEditorContext context = extractContext(editor, psiFile);

            assertNotNull(context);
            assertEquals("    int value = 1;\n}", context.selectedCode());
            assertEquals(EXPECTED_VALUE_LINE_NUMBER, context.lineStart());
            assertEquals(EXPECTED_CLOSING_BRACE_LINE_NUMBER, context.lineEnd());
        });
    }

    private JaideEditorContext extractContext(
            Editor editor,
            PsiFile psiFile
    ) {
        final DataContext dataContext = SimpleDataContext.builder()
                .add(CommonDataKeys.PROJECT, getFixture().getProject())
                .add(CommonDataKeys.EDITOR, editor)
                .add(CommonDataKeys.VIRTUAL_FILE, psiFile.getVirtualFile())
                .add(CommonDataKeys.PSI_FILE, psiFile)
                .build();

        final AnActionEvent event = AnActionEvent.createEvent(
                dataContext,
                null,
                ActionPlaces.UNKNOWN,
                ActionUiKind.NONE,
                null
        );

        return new JaideEditorContextExtractor().extract(event);
    }
}
