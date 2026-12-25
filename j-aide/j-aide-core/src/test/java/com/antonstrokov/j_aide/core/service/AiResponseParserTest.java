package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import com.antonstrokov.j_aide.core.dto.tests.AiTestGenerationResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.j_aide.core.util.TestConstants.EXPLANATION_SUMMARY;
import static com.antonstrokov.j_aide.core.util.TestConstants.FAST_MODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_LANGUAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiResponseParserTest {

    private static final String EXPLAIN_JSON = """
            {
              "summary": "Example explanation",
              "details": "Details",
              "complexity": "easy",
              "inputType": "code"
            }
            """;
    private static final String TEST_JSON = """
            {
              "summary": "Generated tests",
              "testCode": "class ExampleTest {}",
              "testFramework": "JUnit 5",
              "coveredScenarios": ["example"],
              "confidence": "high"
            }
            """;
    private static final String IMPROVE_WITHOUT_CHANGES_JSON = """
            {
              "summary": "Improvement",
              "improvedCode": "class Example {}",
              "riskHint": "none",
              "confidence": "high"
            }
            """;

    private final AiResponseParser parser = new AiResponseParser(new ObjectMapper());

    @Test
    void shouldParseValidExplanation() throws JsonProcessingException {
        final AiExplainResult result = parser.parseExplainResponse(EXPLAIN_JSON, FAST_MODE, JAVA_LANGUAGE);

        assertEquals(EXPLANATION_SUMMARY, result.getExplanation().getSummary());
        assertEquals(FAST_MODE, result.getMode());
        assertEquals(JAVA_LANGUAGE, result.getLanguage());
        assertNull(result.getRawJson());
        assertFalse(result.getRetried());
    }

    @Test
    void shouldRejectInvalidJson() {
        assertThrows(JsonProcessingException.class,
                () -> parser.parseExplainResponse("not json", FAST_MODE, JAVA_LANGUAGE));
    }

    @Test
    void shouldRejectMissingSummary() {
        final RuntimeException exception = assertThrows(RuntimeException.class,
                () -> parser.parseExplainResponse("{}", FAST_MODE, JAVA_LANGUAGE));

        assertEquals("Invalid AI JSON structure: summary is missing", exception.getMessage());
    }

    @Test
    void shouldSupplyDefaultTestRiskHint() throws JsonProcessingException {
        final AiTestGenerationResult result = parser.parseTestGenerationResponse(TEST_JSON, FAST_MODE, JAVA_LANGUAGE);

        assertEquals("Явных рисков не обнаружено", result.getTestResult().getRiskHint());
    }

    @Test
    void shouldRejectMissingImproveChanges() {
        final RuntimeException exception = assertThrows(RuntimeException.class,
                () -> parser.parseImproveResponse(IMPROVE_WITHOUT_CHANGES_JSON, FAST_MODE, JAVA_LANGUAGE));

        assertEquals("Invalid AI JSON structure: changes is missing", exception.getMessage());
    }
}
