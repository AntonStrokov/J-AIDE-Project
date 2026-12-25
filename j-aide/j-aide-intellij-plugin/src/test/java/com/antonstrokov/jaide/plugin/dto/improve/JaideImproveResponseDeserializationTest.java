package com.antonstrokov.jaide.plugin.dto.improve;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.IMPROVED_METHOD_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.METHOD_SYMBOL_KIND;
import static com.antonstrokov.jaide.plugin.util.TestConstants.ORIGINAL_METHOD_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.RENAME_OPERATION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class JaideImproveResponseDeserializationTest {

    private static final String STRUCTURED_CHANGE_FACTS_JSON = """
                {
                  "improvement": {
                    "summary": "Improved method name",
                    "improvedCode": "class Example { void executeProgram() {} }",
                    "changes": [
                      "Метод main переименован в executeProgram"
                    ],
                    "changeFacts": [
                      {
                        "operation": "rename",
                        "symbolKind": "method",
                        "before": "main",
                        "after": "executeProgram"
                      }
                    ],
                    "riskHint": "low",
                    "confidence": "high"
                  },
                  "success": true
                }
                """;

    private static final String LEGACY_IMPROVE_JSON = """
                {
                  "improvement": {
                    "summary": "Improved code",
                    "improvedCode": "class Example {}",
                    "changes": [],
                    "riskHint": "none",
                    "confidence": "high"
                  },
                  "success": true
                }
                """;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldDeserializeStructuredChangeFacts() throws Exception {
        final String json = STRUCTURED_CHANGE_FACTS_JSON;

        final JaideImproveResponse response =
                objectMapper.readValue(
                        json,
                        JaideImproveResponse.class
                );

        assertNotNull(response.improvement());
        assertNotNull(response.improvement().changeFacts());
        assertEquals(
                1,
                response.improvement().changeFacts().size()
        );

        final JaideImproveChangeFact changeFact =
                response.improvement().changeFacts().getFirst();

        assertEquals(RENAME_OPERATION, changeFact.operation());
        assertEquals(METHOD_SYMBOL_KIND, changeFact.symbolKind());
        assertEquals(ORIGINAL_METHOD_NAME, changeFact.before());
        assertEquals(IMPROVED_METHOD_NAME, changeFact.after());
    }

    @Test
    void shouldAllowMissingStructuredChangeFacts() throws Exception {
        final String json = LEGACY_IMPROVE_JSON;

        final JaideImproveResponse response =
                objectMapper.readValue(
                        json,
                        JaideImproveResponse.class
                );

        assertNotNull(response.improvement());
        assertNull(response.improvement().changeFacts());
    }
}
