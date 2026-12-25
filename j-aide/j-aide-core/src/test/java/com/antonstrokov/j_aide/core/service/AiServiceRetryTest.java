package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.dto.explain.AiExplainResult;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.j_aide.core.util.TestConstants.EXAMPLE_CODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.EXPLANATION_SUMMARY;
import static com.antonstrokov.j_aide.core.util.TestConstants.FAST_MODE;
import static com.antonstrokov.j_aide.core.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.j_aide.core.util.TestSupport.createAiService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiServiceRetryTest {

    private static final String SMART_MODE = "SMART";
    private static final String FIRST_INVALID = "first invalid response";
    private static final String SECOND_INVALID = "second invalid response";
    private static final int MAX_LENGTH = 1000;
    private static final int RETRY_CALL_COUNT = 2;
    private static final String VALID_JSON = """
            {
              "summary": "Example explanation",
              "details": "Details",
              "complexity": "easy",
              "inputType": "code"
            }
            """;

    private final OllamaChatModel model = mock(OllamaChatModel.class);
    private final AiService service = createAiService(model, MAX_LENGTH);

    @Test
    void shouldReturnFallbackWithoutRetryInFastMode() {
        when(model.chat(anyString())).thenReturn(FIRST_INVALID);

        final AiExplainResult result = explain(FAST_MODE);

        assertEquals(FIRST_INVALID, result.getRawJson());
        assertFalse(result.getRetried());
        verify(model).chat(anyString());
    }

    @Test
    void shouldReturnStructuredResultAfterSuccessfulRetry() {
        when(model.chat(anyString())).thenReturn(FIRST_INVALID, VALID_JSON);

        final AiExplainResult result = explain(SMART_MODE);

        assertEquals(EXPLANATION_SUMMARY, result.getExplanation().getSummary());
        assertNull(result.getRawJson());
        assertTrue(result.getRetried());
        verify(model, times(RETRY_CALL_COUNT)).chat(anyString());
    }

    @Test
    void shouldReturnSecondResponseWhenRetryParsingFails() {
        when(model.chat(anyString())).thenReturn(FIRST_INVALID, SECOND_INVALID);

        final AiExplainResult result = explain(SMART_MODE);

        assertEquals(SECOND_INVALID, result.getRawJson());
        assertFalse(result.getRetried());
        verify(model, times(RETRY_CALL_COUNT)).chat(anyString());
    }

    @Test
    void shouldReturnOriginalResponseWhenRetryCallFails() {
        when(model.chat(anyString())).thenReturn(FIRST_INVALID)
                .thenThrow(new IllegalStateException("Retry unavailable"));

        final AiExplainResult result = explain(SMART_MODE);

        assertEquals(FIRST_INVALID, result.getRawJson());
        assertFalse(result.getRetried());
        verify(model, times(RETRY_CALL_COUNT)).chat(anyString());
    }

    private AiExplainResult explain(String mode) {
        return service.explain(EXAMPLE_CODE, mode, JAVA_LANGUAGE, null, null, null, null, null, null, null);
    }
}
