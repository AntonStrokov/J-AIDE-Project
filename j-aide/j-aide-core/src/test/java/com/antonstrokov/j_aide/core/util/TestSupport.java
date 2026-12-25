package com.antonstrokov.j_aide.core.util;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.service.AiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.ollama.OllamaChatModel;

import static com.antonstrokov.j_aide.core.util.TestConstants.HTTP_URL_TEMPLATE;
import static com.antonstrokov.j_aide.core.util.TestConstants.LOOPBACK_HOST;
import static com.antonstrokov.j_aide.core.util.TestConstants.OLLAMA_CODE_MAX_LENGTH;
import static com.antonstrokov.j_aide.core.util.TestConstants.OLLAMA_ERROR_MAX_LENGTH;
import static com.antonstrokov.j_aide.core.util.TestConstants.OLLAMA_STRUCTURAL_CONTEXT_MAX_LENGTH;
import static com.antonstrokov.j_aide.core.util.TestConstants.OLLAMA_TEMPERATURE;

public final class TestSupport {

    private TestSupport() {
    }

    public static AiProperties createAiProperties(int maxLength) {
        return new AiProperties(null,
                new AiProperties.Limits(maxLength, maxLength, maxLength));
    }

    public static AiService createAiService(OllamaChatModel model, int maxLength) {
        return new AiService(model, createAiProperties(maxLength), new ObjectMapper());
    }

    public static AiProperties createOllamaProperties(int port, String model, long timeoutSeconds) {
        return new AiProperties(
                new AiProperties.Ollama(
                        HTTP_URL_TEMPLATE.formatted(LOOPBACK_HOST, port),
                        model,
                        OLLAMA_TEMPERATURE,
                        timeoutSeconds
                ),
                new AiProperties.Limits(
                        OLLAMA_CODE_MAX_LENGTH,
                        OLLAMA_ERROR_MAX_LENGTH,
                        OLLAMA_STRUCTURAL_CONTEXT_MAX_LENGTH
                )
        );
    }
}
