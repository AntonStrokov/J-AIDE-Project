package com.antonstrokov.jaide.plugin.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideSurroundingContextExtractorTest {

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
                2000
        );

        final String expected = documentText.substring(0, selectionStart)
                + "<SELECTED_CODE>"
                + documentText.substring(selectionEnd);

        assertEquals(expected, surroundingContext);
    }

    @Test
    void shouldLimitContextAroundSelection() {
        final String documentText =
                "0123456789" +
                        "SELECTED" +
                        "abcdefghij";

        final int selectionStart = documentText.indexOf("SELECTED");
        final int selectionEnd = selectionStart + "SELECTED".length();

        final String surroundingContext = extractor.extract(
                documentText,
                selectionStart,
                selectionEnd,
                10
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
                2000
        );

        assertEquals("", surroundingContext);
    }
}
