package com.antonstrokov.jaide.plugin.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideImprovementIndentationServiceTest {

    private final JaideImprovementIndentationService service =
            new JaideImprovementIndentationService();

    @Test
    void restoresIndentationOfSelectedMethodAndPreservesLineEndings() {
        final String original = "    void x() {\r\n"
                + "        System.out.println(\"Hello\");\r\n"
                + "    }";
        final String proposed = "void printGreeting() {\r\n"
                + "    System.out.println(\"Hello\");\r\n"
                + "}";
        final String expected = "    void printGreeting() {\r\n"
                + "        System.out.println(\"Hello\");\r\n"
                + "    }";

        assertEquals(expected, service.alignWithSelection(original, proposed));
    }

    @Test
    void leavesAlreadyAlignedCodeUnchanged() {
        final String original = "    void x() {\n"
                + "        System.out.println(\"Hello\");\n"
                + "    }";
        final String proposed = "    void printGreeting() {\n"
                + "        System.out.println(\"Hello\");\n"
                + "    }";

        assertEquals(proposed, service.alignWithSelection(original, proposed));
    }

    @Test
    void treatsOnlyRemovedCommonIndentationAsNoOp() {
        final String original = "    void x() {\n"
                + "        System.out.println(\"Hello\");\n"
                + "    }";
        final String proposed = "void x() {\n"
                + "    System.out.println(\"Hello\");\n"
                + "}";

        final String aligned = service.alignWithSelection(original, proposed);

        assertTrue(new JaideImprovementValidationService()
                .isNoOpImprovement(original, aligned));
    }
}
