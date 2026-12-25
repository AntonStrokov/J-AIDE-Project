package com.antonstrokov.jaide.plugin.language;

import org.junit.jupiter.api.Test;

import static com.antonstrokov.jaide.plugin.util.TestConstants.JAVA_LANGUAGE;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_FILE_NAME;
import static com.antonstrokov.jaide.plugin.util.TestConstants.KOTLIN_LANGUAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideLanguageResolverTest {
    private final JaideLanguageResolver resolver = new JaideLanguageResolver();

    @Test
    void prefersKnownPsiLanguageOverFileExtension() {
        assertEquals(JAVA_LANGUAGE, resolver.resolve("JAVA", KOTLIN_FILE_NAME));
    }

    @Test
    void fallsBackToFileExtensionWhenPsiLanguageIsUnavailable() {
        assertEquals(KOTLIN_LANGUAGE, resolver.resolve(null, KOTLIN_FILE_NAME));
        assertEquals("sql", resolver.resolve("TEXT", "query.sql"));
    }
}
