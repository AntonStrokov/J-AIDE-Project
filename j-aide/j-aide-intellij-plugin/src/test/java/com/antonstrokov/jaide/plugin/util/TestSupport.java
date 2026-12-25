package com.antonstrokov.jaide.plugin.util;

import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveChangeFact;
import com.intellij.openapi.editor.Document;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.CodeInsightTestFixture;

import static com.antonstrokov.jaide.plugin.util.TestConstants.METHOD_SYMBOL_KIND;
import static com.antonstrokov.jaide.plugin.util.TestConstants.RENAME_OPERATION;
import static org.junit.jupiter.api.Assertions.fail;

public final class TestSupport {

    private TestSupport() {
    }

    public static JaideImproveChangeFact createMethodRenameFact(String before, String after) {
        return new JaideImproveChangeFact(RENAME_OPERATION, METHOD_SYMBOL_KIND, before, after);
    }

    public static Document configureDocument(CodeInsightTestFixture fixture, String fileName, String source) {
        final PsiFile psiFile = fixture.configureByText(fileName, source);
        return fixture.getDocument(psiFile);
    }

    public static int findRequiredOffset(String source, String marker, int fromIndex) {
        final int offset = source.indexOf(marker, fromIndex);
        if (offset < 0) {
            fail("Marker was not found in source: %s".formatted(marker));
        }
        return offset;
    }

    public static int findRequiredEndOffset(String source, String marker, int fromIndex) {
        return findRequiredOffset(source, marker, fromIndex) + marker.length();
    }
}
