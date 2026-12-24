package com.antonstrokov.j_aide.core.service;

import com.antonstrokov.j_aide.core.config.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.antonstrokov.j_aide.core.util.Constants.BLANK_FIELD_MESSAGE;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_FILE_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_IDE_VERSION;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LINE_END;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_LINE_START;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_MODULE_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_PLUGIN_VERSION;
import static com.antonstrokov.j_aide.core.util.Constants.FIELD_PROJECT_NAME;
import static com.antonstrokov.j_aide.core.util.Constants.MAX_CODE_LENGTH_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.MAX_ERROR_LENGTH_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.MAX_STRUCTURAL_CONTEXT_LENGTH_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.MIN_LINE_NUMBER;
import static com.antonstrokov.j_aide.core.util.Constants.MIN_LINE_NUMBER_MESSAGE;

final class AiRequestValidator {

    private static final Logger LOG = LoggerFactory.getLogger(AiRequestValidator.class);
    private final AiProperties aiProperties;

    AiRequestValidator(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    void validateAiRequestInput(
            String code,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        validateCode(code);
        validateRequestMetadata(fileName, lineStart, lineEnd, projectName, moduleName, pluginVersion, ideVersion);
    }

    void validateErrorRequestInput(
            String errorText,
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        validateErrorText(errorText);
        validateRequestMetadata(fileName, lineStart, lineEnd, projectName, moduleName, pluginVersion, ideVersion);
    }

    void validateStructuralContext(String structuralContext) {
        if (structuralContext == null || structuralContext.isBlank()) {
            return;
        }

        final int maxLength = aiProperties.limits().structuralContextMaxLength();
        LOG.info(MAX_STRUCTURAL_CONTEXT_LENGTH_LOG, maxLength);

        if (structuralContext.length() > maxLength) {
            throw new IllegalArgumentException("Structural context is too long");
        }
    }

    private void validateRequestMetadata(
            String fileName,
            Integer lineStart,
            Integer lineEnd,
            String projectName,
            String moduleName,
            String pluginVersion,
            String ideVersion
    ) {
        validateLineRange(lineStart, lineEnd);
        validateOptionalTextField(fileName, FIELD_FILE_NAME);
        validateOptionalTextField(projectName, FIELD_PROJECT_NAME);
        validateOptionalTextField(moduleName, FIELD_MODULE_NAME);
        validateOptionalTextField(pluginVersion, FIELD_PLUGIN_VERSION);
        validateOptionalTextField(ideVersion, FIELD_IDE_VERSION);
    }

    private void validateLineRange(Integer lineStart, Integer lineEnd) {
        if (lineStart != null && lineStart < MIN_LINE_NUMBER) {
            throw new IllegalArgumentException(MIN_LINE_NUMBER_MESSAGE.formatted(FIELD_LINE_START, MIN_LINE_NUMBER));
        }

        if (lineEnd != null && lineEnd < MIN_LINE_NUMBER) {
            throw new IllegalArgumentException(MIN_LINE_NUMBER_MESSAGE.formatted(FIELD_LINE_END, MIN_LINE_NUMBER));
        }

        if (lineStart != null && lineEnd != null && lineStart > lineEnd) {
            throw new IllegalArgumentException("lineStart must be <= lineEnd");
        }
    }

    private void validateOptionalTextField(String value, String fieldName) {
        if (value != null && value.isBlank()) {
            throw new IllegalArgumentException(BLANK_FIELD_MESSAGE.formatted(fieldName));
        }
    }

    private void validateCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Code is empty");
        }

        final int maxLength = aiProperties.limits().codeMaxLength();
        LOG.info(MAX_CODE_LENGTH_LOG, maxLength);

        if (code.length() > maxLength) {
            throw new IllegalArgumentException("Code is too long");
        }
    }

    private void validateErrorText(String errorText) {
        if (errorText == null || errorText.isBlank()) {
            throw new IllegalArgumentException("Error text is empty");
        }

        final int maxLength = aiProperties.limits().errorMaxLength();
        LOG.info(MAX_ERROR_LENGTH_LOG, maxLength);

        if (errorText.length() > maxLength) {
            throw new IllegalArgumentException("Error text is too long");
        }
    }
}
