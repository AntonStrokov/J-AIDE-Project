package com.antonstrokov.jaide.plugin.error;

import com.antonstrokov.jaide.plugin.client.JaideBackendException;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.TRACE_ID;
import static java.net.HttpURLConnection.HTTP_BAD_REQUEST;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideErrorMessageBuilderTest {

    private static final String EMPTY_CODE_ERROR_JSON = "{\"error\":\"Code is empty\"}";
    private final JaideErrorMessageBuilder builder = new JaideErrorMessageBuilder();

    @Test
    void shouldShowRequestIdOnSeparateLineWhenPresent() {
        final var exception = new JaideBackendException(HTTP_BAD_REQUEST, EMPTY_CODE_ERROR_JSON, TRACE_ID);

        assertEquals("J-Aide request failed: Code is empty\nRequest ID: test-trace-id", builder.build(exception));
    }

    @Test
    void shouldKeepOriginalMessageWhenRequestIdIsMissing() {
        final var exception = new JaideBackendException(HTTP_BAD_REQUEST, EMPTY_CODE_ERROR_JSON);

        assertEquals("J-Aide request failed: Code is empty", builder.build(exception));
    }
}
