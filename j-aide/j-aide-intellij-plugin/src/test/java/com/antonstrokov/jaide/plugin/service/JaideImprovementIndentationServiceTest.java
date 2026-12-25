package com.antonstrokov.jaide.plugin.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideImprovementIndentationServiceTest {

    private static final String CRLF = "\r\n";
    private static final String LF = "\n";
    private static final String INDENTED_ORIGINAL_METHOD = "    void x() {";
    private static final String ORIGINAL_METHOD = "void x() {";
    private static final String INDENTED_RENAMED_METHOD = "    void printGreeting() {";
    private static final String RENAMED_METHOD = "void printGreeting() {";
    private static final String INDENTED_HELLO_STATEMENT = "        System.out.println(\"Hello\");";
    private static final String HELLO_STATEMENT = "    System.out.println(\"Hello\");";
    private static final String INDENTED_CLOSING_BRACE = "    }";
    private static final String CLOSING_BRACE = "}";

    private final JaideImprovementIndentationService service =
            new JaideImprovementIndentationService();

    @Test
    void restoresIndentationOfSelectedMethodAndPreservesLineEndings() {
        final String original = String.join(CRLF,
                INDENTED_ORIGINAL_METHOD, INDENTED_HELLO_STATEMENT, INDENTED_CLOSING_BRACE);
        final String proposed = String.join(CRLF, RENAMED_METHOD, HELLO_STATEMENT, CLOSING_BRACE);
        final String expected = String.join(CRLF,
                INDENTED_RENAMED_METHOD, INDENTED_HELLO_STATEMENT, INDENTED_CLOSING_BRACE);

        assertEquals(expected, service.alignWithSelection(original, proposed));
    }

    @Test
    void leavesAlreadyAlignedCodeUnchanged() {
        final String original = String.join(LF,
                INDENTED_ORIGINAL_METHOD, INDENTED_HELLO_STATEMENT, INDENTED_CLOSING_BRACE);
        final String proposed = String.join(LF,
                INDENTED_RENAMED_METHOD, INDENTED_HELLO_STATEMENT, INDENTED_CLOSING_BRACE);

        assertEquals(proposed, service.alignWithSelection(original, proposed));
    }

    @Test
    void treatsOnlyRemovedCommonIndentationAsNoOp() {
        final String original = String.join(LF,
                INDENTED_ORIGINAL_METHOD, INDENTED_HELLO_STATEMENT, INDENTED_CLOSING_BRACE);
        final String proposed = String.join(LF, ORIGINAL_METHOD, HELLO_STATEMENT, CLOSING_BRACE);

        final String aligned = service.alignWithSelection(original, proposed);

        assertTrue(new JaideImprovementValidationService()
                .isNoOpImprovement(original, aligned));
    }
}
