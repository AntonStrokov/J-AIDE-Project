package com.antonstrokov.jaide.plugin.error;

import com.antonstrokov.jaide.plugin.client.JaideBackendException;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.TRACE_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideErrorMessageBuilderTest {
    private final JaideErrorMessageBuilder builder = new JaideErrorMessageBuilder();

    @Test
    void shouldShowRequestIdOnSeparateLineWhenPresent() {
        final var exception = new JaideBackendException(400, "{\"error\":\"Code is empty\"}", TRACE_ID);

        assertEquals("J-Aide request failed: Code is empty\nRequest ID: test-trace-id", builder.build(exception));
    }

    @Test
    void shouldKeepOriginalMessageWhenRequestIdIsMissing() {
        final var exception = new JaideBackendException(400, "{\"error\":\"Code is empty\"}");

        assertEquals("J-Aide request failed: Code is empty", builder.build(exception));
    }
}
