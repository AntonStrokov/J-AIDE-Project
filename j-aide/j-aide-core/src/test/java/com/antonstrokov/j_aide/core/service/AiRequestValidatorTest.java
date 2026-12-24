package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.config.AiProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiRequestValidatorTest {

    private static final int MAX_LENGTH = 8;
    private static final int INVALID_LINE = 0;
    private static final int FIRST_LINE = 1;
    private static final int SECOND_LINE = 2;
    private static final String VALID_CODE = "class A";
    private static final String LONG_TEXT = "long input text";
    private static final String BLANK_TEXT = " ";

    private final AiRequestValidator validator = new AiRequestValidator(
            new AiProperties(null, new AiProperties.Limits(MAX_LENGTH, MAX_LENGTH, MAX_LENGTH))
    );

    @Test
    void shouldAcceptAbsentOptionalMetadata() {
        assertDoesNotThrow(() -> validator.validateAiRequestInput(
                VALID_CODE, null, null, null, null, null, null, null
        ));
    }

    @Test
    void shouldRejectBlankCode() {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validateAiRequestInput(BLANK_TEXT, null, null, null, null, null, null, null));

        assertEquals("Code is empty", exception.getMessage());
    }

    @Test
    void shouldRejectOversizedCode() {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validateAiRequestInput(LONG_TEXT, null, null, null, null, null, null, null));

        assertEquals("Code is too long", exception.getMessage());
    }

    @Test
    void shouldRejectOversizedErrorText() {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validateErrorRequestInput(LONG_TEXT, null, null, null, null, null, null, null));

        assertEquals("Error text is too long", exception.getMessage());
    }

    @Test
    void shouldRejectZeroLineStart() {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validateAiRequestInput(VALID_CODE, null, INVALID_LINE, FIRST_LINE,
                        null, null, null, null));

        assertEquals("lineStart must be >= 1", exception.getMessage());
    }

    @Test
    void shouldRejectReversedLineRange() {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validateAiRequestInput(VALID_CODE, null, SECOND_LINE, FIRST_LINE,
                        null, null, null, null));

        assertEquals("lineStart must be <= lineEnd", exception.getMessage());
    }

    @Test
    void shouldRejectBlankFileName() {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> validator.validateAiRequestInput(VALID_CODE, BLANK_TEXT, null, null,
                        null, null, null, null));

        assertEquals("fileName must not be blank", exception.getMessage());
    }
}
