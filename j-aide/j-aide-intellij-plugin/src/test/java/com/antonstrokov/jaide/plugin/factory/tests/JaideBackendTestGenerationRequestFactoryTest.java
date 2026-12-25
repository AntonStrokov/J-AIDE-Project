package com.antonstrokov.jaide.plugin.factory.tests;

import com.antonstrokov.jaide.plugin.dto.tests.JaideBackendTestGenerationRequest;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationRequest;
import com.antonstrokov.jaide.plugin.model.JaideExplainMode;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_KOTLIN_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.IDE_VERSION_2026_2;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_ADD_FUNCTION;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideBackendTestGenerationRequestFactoryTest {

    private final JaideBackendTestGenerationRequestFactory factory =
            new JaideBackendTestGenerationRequestFactory();

    @Test
    void shouldUseResolvedKotlinLanguage() {
        final JaideTestGenerationRequest request = new JaideTestGenerationRequest(
                "fun calculate(): Int = 42",
                "",
                "",
                JaideExplainMode.SMART,
                JAVA_FILE_NAME,
                KOTLIN_LANGUAGE,
                1,
                1,
                PROJECT_NAME,
                MODULE_NAME,
                IDE_VERSION_2026_2
        );

        final JaideBackendTestGenerationRequest backendRequest = factory.create(request);

        assertEquals(KOTLIN_LANGUAGE, backendRequest.language());
    }

    @Test
    void shouldUseResolvedJavaLanguage() {
        final JaideTestGenerationRequest request = new JaideTestGenerationRequest(
                "class Example {}",
                "",
                "",
                JaideExplainMode.SMART,
                JAVA_FILE_NAME,
                JAVA_LANGUAGE,
                1,
                1,
                PROJECT_NAME,
                MODULE_NAME,
                IDE_VERSION_2026_2
        );

        final JaideBackendTestGenerationRequest backendRequest = factory.create(request);

        assertEquals(JAVA_LANGUAGE, backendRequest.language());
    }

    @Test
    void shouldPassSurroundingContextToBackendRequest() {
        final String surroundingContext = """
                class Calculator {
                    <SELECTED_CODE>
                }
                """;

        final JaideTestGenerationRequest request = new JaideTestGenerationRequest(
                KOTLIN_ADD_FUNCTION,
                "",
                surroundingContext,
                JaideExplainMode.SMART,
                CALCULATOR_KOTLIN_FILE_NAME,
                KOTLIN_LANGUAGE,
                1,
                1,
                PROJECT_NAME,
                MODULE_NAME,
                IDE_VERSION_2026_2
        );

        final JaideBackendTestGenerationRequest backendRequest = factory.create(request);

        assertEquals(surroundingContext, backendRequest.surroundingContext());
    }

    @Test
    void shouldPassStructuralContextToBackendRequest() {
        final String structuralContext = """
                package com.example
                import com.example.api.CustomPayload
                class Calculator
                """;

        final JaideTestGenerationRequest request = new JaideTestGenerationRequest(
                KOTLIN_ADD_FUNCTION,
                structuralContext,
                "",
                JaideExplainMode.SMART,
                CALCULATOR_KOTLIN_FILE_NAME,
                KOTLIN_LANGUAGE,
                1,
                1,
                PROJECT_NAME,
                MODULE_NAME,
                IDE_VERSION_2026_2
        );

        final JaideBackendTestGenerationRequest backendRequest = factory.create(request);

        assertEquals(structuralContext, backendRequest.structuralContext());
    }
}
