package com.antonstrokov.j_aide.core.util;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.service.AiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.ollama.OllamaChatModel;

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
}
