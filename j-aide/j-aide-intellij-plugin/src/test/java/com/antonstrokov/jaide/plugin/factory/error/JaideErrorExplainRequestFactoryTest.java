package com.antonstrokov.jaide.plugin.factory.error;

import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplainRequest;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInput;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInputSource;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.IDE_VERSION_2025_1;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JaideErrorExplainRequestFactoryTest {

    private final JaideErrorExplainRequestFactory factory =
            new JaideErrorExplainRequestFactory();

    @Test
    void shouldPreserveSourceMetadataForEditorSelection() {
        final JaideRuntimeErrorInput input = new JaideRuntimeErrorInput(
                "java.lang.NullPointerException",
                JAVA_FILE_NAME,
                10,
                12,
                PROJECT_NAME,
                IDE_VERSION_2025_1,
                MODULE_NAME,
                JaideRuntimeErrorInputSource.EDITOR_SELECTION
        );

        final JaideErrorExplainRequest request = factory.create(input);

        assertEquals(JAVA_FILE_NAME, request.fileName());
        assertEquals(10, request.lineStart());
        assertEquals(12, request.lineEnd());
        assertEquals(MODULE_NAME, request.moduleName());
    }

    @Test
    void shouldOmitSourceMetadataForConsoleSelection() {
        final JaideRuntimeErrorInput input = new JaideRuntimeErrorInput(
                "java.lang.NullPointerException",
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
