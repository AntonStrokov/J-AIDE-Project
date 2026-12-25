package com.antonstrokov.jaide.plugin.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideSurroundingContextExtractorTest {

    private static final String SELECTION_MARKER = "SELECTED";
    private static final String SELECTED_CODE_PLACEHOLDER = "<SELECTED_CODE>";
    private static final int CONTEXT_LIMIT = 2000;
    private static final int LIMITED_CONTEXT_LENGTH = 10;

    private final JaideSurroundingContextExtractor extractor =
            new JaideSurroundingContextExtractor();

    @Test
    void shouldExtractContextAroundSelectionWithoutDuplicatingSelectedCode() {
        final String documentText = """
                class Calculator {
                    fun add(a: Int, b: Int): Int {
                        return a + b
                    }
                }
                """;

        final String selectedCode = """
                fun add(a: Int, b: Int): Int {
                        return a + b
                    }""";

        final int selectionStart = documentText.indexOf(selectedCode);
        final int selectionEnd = selectionStart + selectedCode.length();

        final String surroundingContext = extractor.extract(
                documentText,
                selectionStart,
                selectionEnd,
                CONTEXT_LIMIT
        );

        final String expected = documentText.substring(0, selectionStart) +
                SELECTED_CODE_PLACEHOLDER +
                documentText.substring(selectionEnd);

        assertEquals(expected, surroundingContext);
    }

    @Test
    void shouldLimitContextAroundSelection() {
        final String documentText =
                "0123456789" +
                        SELECTION_MARKER +
                        "abcdefghij";

        final int selectionStart = documentText.indexOf(SELECTION_MARKER);
        final int selectionEnd = selectionStart + SELECTION_MARKER.length();

        final String surroundingContext = extractor.extract(
                documentText,
                selectionStart,
                selectionEnd,
                LIMITED_CONTEXT_LENGTH
        );

        assertEquals("56789<SELECTED_CODE>abcde", surroundingContext);
    }

    @Test
    void shouldReturnEmptyContextWhenWholeDocumentIsSelected() {
        final String documentText = """
                class Calculator {
                }
                """;

        final String surroundingContext = extractor.extract(
                documentText,
                0,
                documentText.length(),
                CONTEXT_LIMIT
        );

        assertEquals("", surroundingContext);
    }
}
