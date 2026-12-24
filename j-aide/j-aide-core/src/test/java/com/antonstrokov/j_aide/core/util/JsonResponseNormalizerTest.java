package com.antonstrokov.j_aide.core.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonResponseNormalizerTest {

    private static final String JSON_RESPONSE = "{\"summary\":\"ok\"}";
    private static final String INVALID_RESPONSE = "not json";
    private static final String INCOMPLETE_RESPONSE = "prefix {\"summary\":\"ok\"";

    @Test
    void shouldPreserveValidJson() {
        final String result = JsonResponseNormalizer.normalizeJsonCandidate(JSON_RESPONSE);

        assertEquals(JSON_RESPONSE, result);
    }

    @Test
    void shouldRemoveMarkdownFences() {
        final String response = "```json\n%s\n```".formatted(JSON_RESPONSE);

        final String result = JsonResponseNormalizer.normalizeJsonCandidate(response);

        assertEquals(JSON_RESPONSE, result);
    }

    @Test
    void shouldRemoveSurroundingText() {
        final String response = "prefix %s suffix".formatted(JSON_RESPONSE);

        final String result = JsonResponseNormalizer.normalizeJsonCandidate(response);

        assertEquals(JSON_RESPONSE, result);
    }

    @Test
    void shouldTrimInvalidResponse() {
        final String response = "  %s  ".formatted(INVALID_RESPONSE);

        final String result = JsonResponseNormalizer.normalizeJsonCandidate(response);

        assertEquals(INVALID_RESPONSE, result);
    }

    @Test
    void shouldPreserveIncompleteResponse() {
        final String result = JsonResponseNormalizer.normalizeJsonCandidate(INCOMPLETE_RESPONSE);

        assertEquals(INCOMPLETE_RESPONSE, result);
    }
}
