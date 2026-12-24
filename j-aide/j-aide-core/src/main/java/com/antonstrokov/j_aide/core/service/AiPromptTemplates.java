package com.antonstrokov.j_aide.core.service;

import dev.langchain4j.model.input.PromptTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import static com.antonstrokov.j_aide.core.util.Constants.DEEP_MODE;
import static com.antonstrokov.j_aide.core.util.Constants.FAST_MODE;
import static com.antonstrokov.j_aide.core.util.Constants.JAVA_LANGUAGE;

public final class AiPromptTemplates {

    public static final PromptTemplate FAST_TEMPLATE = loadTemplate("fast.txt");
    public static final PromptTemplate SMART_TEMPLATE = loadTemplate("smart.txt");
    public static final PromptTemplate DEEP_TEMPLATE = loadTemplate("deep.txt");
    public static final PromptTemplate IMPROVE_TEMPLATE = loadTemplate("improve.txt");
    public static final PromptTemplate TEST_GENERATION_TEMPLATE = loadTemplate("java-tests.txt");
    public static final PromptTemplate GENERIC_TEST_GENERATION_TEMPLATE = loadTemplate("generic-tests.txt");
    public static final PromptTemplate ERROR_EXPLAIN_TEMPLATE = loadTemplate("error.txt");

    private static final String RESOURCE_PATH = "/prompts/%s";

    public static PromptTemplate resolveImproveTemplate() {
        return IMPROVE_TEMPLATE;
    }

    public static PromptTemplate resolveErrorExplainTemplate() {
        return ERROR_EXPLAIN_TEMPLATE;
    }

    public static PromptTemplate resolveTestGenerationTemplate() {
        return TEST_GENERATION_TEMPLATE;
    }

    public static PromptTemplate resolveTestGenerationTemplate(String language) {
        if (language == null || language.isBlank() || JAVA_LANGUAGE.equalsIgnoreCase(language)) {
            return TEST_GENERATION_TEMPLATE;
        }

        return GENERIC_TEST_GENERATION_TEMPLATE;
    }

    public static PromptTemplate resolveTemplate(String effectiveMode) {
        return switch (effectiveMode) {
            case FAST_MODE -> FAST_TEMPLATE;
            case DEEP_MODE -> DEEP_TEMPLATE;
            default -> SMART_TEMPLATE;
        };
    }

    private static PromptTemplate loadTemplate(String fileName) {
        final String path = RESOURCE_PATH.formatted(fileName);

        try (InputStream stream = AiPromptTemplates.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Prompt resource not found: %s".formatted(path));
            }

            return PromptTemplate.from(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to read prompt resource: %s".formatted(path), exception);
        }
    }
}
