package com.antonstrokov.jaide.plugin.factory.tests;

import com.antonstrokov.jaide.plugin.context.JaideEditorContext;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationRequest;
import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.CALCULATOR_KOTLIN_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.IDE_VERSION_2026_2;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_ADD_FUNCTION;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.MODULE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.PROJECT_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideTestGenerationRequestFactoryTest {

    private final JaideTestGenerationRequestFactory factory =
            new JaideTestGenerationRequestFactory();

    @Test
    void shouldUseProvidedStructuralContext() {
        final JaideEditorContext context = new JaideEditorContext(
                KOTLIN_ADD_FUNCTION,
                CALCULATOR_KOTLIN_FILE_NAME,
                KOTLIN_LANGUAGE,
                2,
                2,
                20,
                57,
                PROJECT_NAME,
                MODULE_NAME,
                IDE_VERSION_2026_2,
                null
        );

        final String structuralContext = """
                package com.example
                class Calculator
                """;

        final JaideTestGenerationRequest request =
                factory.create(context, structuralContext);

        assertEquals(structuralContext, request.structuralContext());
        assertEquals("", request.surroundingContext());
    }
}
