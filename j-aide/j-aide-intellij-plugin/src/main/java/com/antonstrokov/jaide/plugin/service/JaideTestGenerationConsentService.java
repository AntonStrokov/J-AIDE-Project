package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.MessageDialogBuilder;

import java.util.function.Predicate;

public class JaideTestGenerationConsentService {

    static final String CONSENT_KEY =
            "com.antonstrokov.jaide.generateTests.dataDisclosure.v1";

    private static final String CONSENT_GRANTED_VALUE = Boolean.TRUE.toString();

    private final Predicate<Project> approvalPrompt;

    public JaideTestGenerationConsentService() {
        this(JaideTestGenerationConsentService::askUser);
    }

    JaideTestGenerationConsentService(Predicate<Project> approvalPrompt) {
        this.approvalPrompt = approvalPrompt;
    }

    public boolean confirm(Project project) {
        final PropertiesComponent properties =
                PropertiesComponent.getInstance(project);

        if (CONSENT_GRANTED_VALUE.equals(properties.getValue(CONSENT_KEY))) {
            return true;
        }

        if (!approvalPrompt.test(project)) {
            return false;
        }

        properties.setValue(CONSENT_KEY, CONSENT_GRANTED_VALUE);
        return true;
    }

    public void revoke(Project project) {
        PropertiesComponent.getInstance(project).unsetValue(CONSENT_KEY);
    }

    private static boolean askUser(Project project) {
        final String message = JaideUiLabels.TEST_GENERATION_CONSENT_MESSAGE
                .formatted(JaideConstants.BACKEND_BASE_URL);

        return MessageDialogBuilder
                .yesNo(JaideUiLabels.TEST_GENERATION_CONSENT_TITLE, message)
                .yesText(JaideUiLabels.TEST_GENERATION_CONSENT_ALLOW_BUTTON)
                .noText(JaideUiLabels.CANCEL_BUTTON)
                .ask(project);
    }
}
