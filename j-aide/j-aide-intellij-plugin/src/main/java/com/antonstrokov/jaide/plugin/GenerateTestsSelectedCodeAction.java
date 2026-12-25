package com.antonstrokov.jaide.plugin;

import com.antonstrokov.jaide.plugin.client.JaideBackendClient;
import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.context.JaideEditorContext;
import com.antonstrokov.jaide.plugin.context.JaideEditorContextExtractor;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationRequest;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationResponse;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationResult;
import com.antonstrokov.jaide.plugin.error.JaideErrorMessageBuilder;
import com.antonstrokov.jaide.plugin.factory.tests.JaideTestGenerationRequestFactory;
import com.antonstrokov.jaide.plugin.notification.JaideNotificationService;
import com.antonstrokov.jaide.plugin.service.JaideStructuralContextExtractor;
import com.antonstrokov.jaide.plugin.service.JaideTestGenerationConsentService;
import com.antonstrokov.jaide.plugin.service.JaideTestGenerationSourceValidationService;
import com.antonstrokov.jaide.plugin.service.JaideTestGenerationValidationService;
import com.antonstrokov.jaide.plugin.state.JaideLastGeneratedTest;
import com.antonstrokov.jaide.plugin.state.JaideTestGenerationState;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowFactory;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

public class GenerateTestsSelectedCodeAction extends AbstractJaideSelectedCodeAction {
    private static final Logger LOG = Logger.getInstance(GenerateTestsSelectedCodeAction.class);
    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideTestGenerationRequestFactory requestFactory = new JaideTestGenerationRequestFactory();
    private final JaideTestGenerationValidationService validationService =
            new JaideTestGenerationValidationService();
    private final JaideTestGenerationSourceValidationService sourceValidationService =
            new JaideTestGenerationSourceValidationService();
    private final JaideStructuralContextExtractor structuralContextExtractor =
            new JaideStructuralContextExtractor();
    private final JaideTestGenerationConsentService consentService =
            new JaideTestGenerationConsentService();

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        LOG.info("Generate tests selected code action started");

        final JaideEditorContext context = contextExtractor.extract(e);

        if (context == null) {
            LOG.warn("Generate tests action stopped: no selected code");
            notificationService.showWarning(e.getProject(), JaideNotificationMessages.SELECT_CODE_FIRST);
            return;
        }

        if (!consentService.confirm(e.getProject())) {
            LOG.info("Generate tests action canceled: data sharing not approved");
            return;
        }

        LOG.info("Generate tests context extracted, fileName=" + context.fileName() +
                ", selectedCodeLength=" + context.selectedCode().length() +
                ", lineStart=" + context.lineStart() +
                ", lineEnd=" + context.lineEnd());

        new Task.Backgroundable(e.getProject(), JaideConstants.GENERATE_TESTS_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    LOG.info("Extracting structural context");

                    final String structuralContext = structuralContextExtractor.extract(
                            e.getProject(),
                            context.document(),
                            context.selectionStart(),
                            context.selectionEnd()
                    );

                    LOG.info("Structural context extracted, length=" +
                            structuralContext.length());

                    LOG.info("Creating test generation request");

                    final JaideTestGenerationRequest request =
                            requestFactory.create(context, structuralContext);
                    LOG.info("Sending test generation request");

                    final JaideTestGenerationResponse response =
                            JaideBackendClient.getInstance().generateTests(request);
                    final JaideTestGenerationResult result = response.testResult();

                    final boolean blankTestCode =
                            result == null || validationService.isBlankTestCode(result.testCode());

                    if (!response.success() || blankTestCode) {
                        LOG.warn("Generate tests action stopped: responseSuccess=" +
                                response.success() + ", blankTestCode=" + blankTestCode);

                        notificationService.showWarning(
                                e.getProject(),
                                response.success() ?
                                        JaideNotificationMessages.EMPTY_GENERATED_TEST_RECEIVED :
                                        JaideNotificationMessages.TEST_GENERATION_RESPONSE_NOT_STRUCTURED
                        );
                        return;
                    }

                    if (validationService.hasMarkdownCodeFence(result.testCode())) {
                        LOG.warn("Generate tests action stopped: generated test code contains markdown formatting");

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.INVALID_GENERATED_TEST_FORMAT
                        );

                        return;
                    }

                    if (sourceValidationService.hasSyntaxErrors(
                            e.getProject(),
                            context.sourceLanguage(),
                            result.testCode()
                    )) {
                        LOG.warn("Generate tests action stopped: generated Java test code contains syntax errors");

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.INVALID_GENERATED_TEST_SYNTAX
                        );

                        return;
                    }

                    if (sourceValidationService.hasStructuralErrors(
                            e.getProject(),
                            context.sourceLanguage(),
                            result.testCode()
                    )) {
                        LOG.warn(
                                "Generate tests action stopped: generated Java test code has no top-level type " +
                                        "declaration");

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.INVALID_GENERATED_TEST_STRUCTURE
                        );

                        return;
                    }

                    if (sourceValidationService.hasSelectedClassReferenceErrors(
                            e.getProject(),
                            context.document(),
                            context.selectionStart(),
                            context.sourceLanguage(),
                            result.testCode()
                    )) {
                        LOG.warn(
                                "Generate tests action stopped: generated Java test code contains an invalid " +
                                        "selected-class reference"
                        );

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.INVALID_GENERATED_TEST_REFERENCE
                        );

                        return;
                    }

                    final Project project = e.getProject();
                    if (project == null || project.isDisposed()) {
                        return;
                    }

                    JaideTestGenerationState.getInstance(project).setLatestGeneratedTest(
                            new JaideLastGeneratedTest(result.testCode())
                    );

                    LOG.info("Test generation response processed, testCodeLength=" +
                            getLength(result.testCode()));

                    toolWindowService.open(e.getProject());
                    JaideToolWindowFactory.updateTestGeneration(
                            e.getProject(),
                            result
                    );

                } catch (Exception ex) {
                    LOG.warn("Generate tests action failed: " + ex.getMessage(), ex);

                    notificationService.showError(
                            e.getProject(),
                            errorMessageBuilder.build(ex)
                    );
                }
            }
        }.queue();
    }

    private int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
