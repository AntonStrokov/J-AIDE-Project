package com.antonstrokov.jaide.plugin.service;

import com.intellij.ide.util.PropertiesComponent;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase5;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static com.antonstrokov.jaide.plugin.util.TestConstants.TEMP_DIRECTORY_PROPERTY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideTestGenerationConsentServiceTest
        extends LightJavaCodeInsightFixtureTestCase5 {

    @Override
    protected String getTestDataPath() {
        return System.getProperty(TEMP_DIRECTORY_PROPERTY);
    }

    @Test
    void shouldAskAgainAfterRefusalAndRememberApproval() {
        final PropertiesComponent properties =
                PropertiesComponent.getInstance(getFixture().getProject());

        properties.unsetValue(JaideTestGenerationConsentService.CONSENT_KEY);

        try {
            final AtomicInteger refusalPrompts = new AtomicInteger();
            final JaideTestGenerationConsentService refusingService =
                    new JaideTestGenerationConsentService(project -> {
                        refusalPrompts.incrementAndGet();
                        return false;
                    });

            assertFalse(refusingService.confirm(getFixture().getProject()));
            assertFalse(refusingService.confirm(getFixture().getProject()));
            assertEquals(2, refusalPrompts.get());

            final AtomicInteger approvalPrompts = new AtomicInteger();
            final JaideTestGenerationConsentService approvingService =
                    new JaideTestGenerationConsentService(project -> {
                        approvalPrompts.incrementAndGet();
                        return true;
                    });

            assertTrue(approvingService.confirm(getFixture().getProject()));
            assertTrue(approvingService.confirm(getFixture().getProject()));
            assertEquals(1, approvalPrompts.get());
        } finally {
            properties.unsetValue(JaideTestGenerationConsentService.CONSENT_KEY);
        }
    }

    @Test
    void shouldAskAgainAfterApprovalIsRevoked() {
        final PropertiesComponent properties =
                PropertiesComponent.getInstance(getFixture().getProject());

        properties.unsetValue(JaideTestGenerationConsentService.CONSENT_KEY);

        try {
            final AtomicInteger prompts = new AtomicInteger();
            final JaideTestGenerationConsentService service =
                    new JaideTestGenerationConsentService(project -> {
                        prompts.incrementAndGet();
                        return true;
                    });

            assertTrue(service.confirm(getFixture().getProject()));
            assertEquals(1, prompts.get());

            service.revoke(getFixture().getProject());
            assertNull(properties.getValue(JaideTestGenerationConsentService.CONSENT_KEY));

            assertTrue(service.confirm(getFixture().getProject()));
            assertEquals(2, prompts.get());
        } finally {
            properties.unsetValue(JaideTestGenerationConsentService.CONSENT_KEY);
        }
    }
}
