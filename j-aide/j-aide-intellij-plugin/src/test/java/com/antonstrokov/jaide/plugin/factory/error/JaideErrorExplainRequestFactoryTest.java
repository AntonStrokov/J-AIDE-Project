package com.antonstrokov.jaide.plugin.factory.error;

import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplainRequest;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInput;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInputSource;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.EDITOR_SELECTION_END_LINE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.EDITOR_SELECTION_START_LINE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.IDE_VERSION_2025_1;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JaideErrorExplainRequestFactoryTest {

    private static final String NULL_POINTER_EXCEPTION = "java.lang.NullPointerException";

    private final JaideErrorExplainRequestFactory factory =
            new JaideErrorExplainRequestFactory();

    @Test
    void shouldPreserveSourceMetadataForEditorSelection() {
        final JaideRuntimeErrorInput input = new JaideRuntimeErrorInput(
                NULL_POINTER_EXCEPTION,
                JAVA_FILE_NAME,
                EDITOR_SELECTION_START_LINE,
                EDITOR_SELECTION_END_LINE,
                PROJECT_NAME,
                IDE_VERSION_2025_1,
                MODULE_NAME,
                JaideRuntimeErrorInputSource.EDITOR_SELECTION
        );

        final JaideErrorExplainRequest request = factory.create(input);

        assertEquals(JAVA_FILE_NAME, request.fileName());
        assertEquals(EDITOR_SELECTION_START_LINE, request.lineStart());
        assertEquals(EDITOR_SELECTION_END_LINE, request.lineEnd());
        assertEquals(MODULE_NAME, request.moduleName());
    }

    @Test
    void shouldOmitSourceMetadataForConsoleSelection() {
        final JaideRuntimeErrorInput input = new JaideRuntimeErrorInput(
                NULL_POINTER_EXCEPTION,
                null,
                1,
                2,
                PROJECT_NAME,
                IDE_VERSION_2025_1,
                null,
                JaideRuntimeErrorInputSource.CONSOLE_SELECTION
        );

        final JaideErrorExplainRequest request = factory.create(input);

        assertNull(request.fileName());
        assertNull(request.lineStart());
        assertNull(request.lineEnd());
        assertNull(request.moduleName());
        assertEquals(PROJECT_NAME, request.projectName());
    }
}
