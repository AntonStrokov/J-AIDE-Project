package com.antonstrokov.jaide.plugin.factory.error;

import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplainRequest;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.EDITOR_SELECTION_END_LINE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.EDITOR_SELECTION_START_LINE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.CONNECTION_REFUSED_MESSAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.IDE_VERSION_2025_1;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideBackendErrorExplainRequestFactoryTest {

    private static final String RUNTIME_ERROR = "runtime_error";
    private static final String PLUGIN_VERSION = "0.1.2";

    private final JaideBackendErrorExplainRequestFactory factory =
            new JaideBackendErrorExplainRequestFactory();

    @Test
    void shouldResolveLanguageFromFileName() {
        final JaideErrorExplainRequest request = new JaideErrorExplainRequest(
                "java.lang.IllegalStateException",
                RUNTIME_ERROR,
                null,
                KOTLIN_FILE_NAME,
                EDITOR_SELECTION_START_LINE,
                EDITOR_SELECTION_END_LINE,
                PROJECT_NAME,
                null,
                IDE_VERSION_2025_1,
                PLUGIN_VERSION,
                MODULE_NAME
        );

        final JaideErrorExplainRequest backendRequest = factory.create(request);

        assertEquals(KOTLIN_LANGUAGE, backendRequest.language());
    }

    @Test
    void shouldUsePlainTextWhenFileNameIsMissing() {
        final JaideErrorExplainRequest request = new JaideErrorExplainRequest(
                CONNECTION_REFUSED_MESSAGE,
                RUNTIME_ERROR,
                null,
                null,
                null,
                null,
                PROJECT_NAME,
                null,
                IDE_VERSION_2025_1,
                PLUGIN_VERSION,
                null
        );

        final JaideErrorExplainRequest backendRequest = factory.create(request);

        assertEquals("plain_text", backendRequest.language());
    }
}
