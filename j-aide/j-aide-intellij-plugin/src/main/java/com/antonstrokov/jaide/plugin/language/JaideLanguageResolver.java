package com.antonstrokov.jaide.plugin.language;

import java.util.Locale;

import static com.antonstrokov.jaide.plugin.config.JaideConstants.JAVA_LANGUAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.JAVASCRIPT_EXTENSION;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.JAVASCRIPT_LANGUAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.KOTLIN_EXTENSION;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.KOTLIN_LANGUAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.PLAIN_TEXT_LANGUAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.SQL_LANGUAGE;
import static com.antonstrokov.jaide.plugin.config.JaideConstants.XML_LANGUAGE;

public class JaideLanguageResolver {

    public String resolve(String fileName) {
        final String language = mapKnownLanguage(resolveExtension(fileName));
        return language == null ? PLAIN_TEXT_LANGUAGE : language;
    }

    public String resolve(String psiLanguageId, String fileName) {
        final String language = mapKnownLanguage(psiLanguageId);
        return language == null ? resolve(fileName) : language;
    }

    private String mapKnownLanguage(String identifier) {
        if (identifier == null) {
            return null;
        }

        return switch (identifier.toLowerCase(Locale.ROOT)) {
            case JAVA_LANGUAGE -> JAVA_LANGUAGE;
            case KOTLIN_EXTENSION, KOTLIN_LANGUAGE -> KOTLIN_LANGUAGE;
            case SQL_LANGUAGE -> SQL_LANGUAGE;
            case XML_LANGUAGE -> XML_LANGUAGE;
            case JAVASCRIPT_EXTENSION, JAVASCRIPT_LANGUAGE -> JAVASCRIPT_LANGUAGE;
            default -> null;
        };
    }

    private String resolveExtension(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "";
        }

        final int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex == -1 || dotIndex == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(dotIndex + 1);
    }
}
