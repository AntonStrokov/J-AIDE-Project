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

import java.io.IOException;

public class GenerateTestsSelectedCodeAction extends AbstractJaideSelectedCodeAction {

    private static final Logger LOG = Logger.getInstance(GenerateTestsSelectedCodeAction.class);
    private static final String ACTION_STARTED_LOG = "Generate tests selected code action started";
    private static final String NO_SELECTED_CODE_LOG = "Generate tests action stopped: no selected code";
    private static final String CONSENT_REJECTED_LOG = "Generate tests action canceled: data sharing not approved";
    private static final String CONTEXT_EXTRACTED_LOG = """
            Generate tests context extracted, fileName=%s, selectedCodeLength=%s, lineStart=%s, lineEnd=%s\
            """;
    private static final String EXTRACTING_CONTEXT_LOG = "Extracting structural context";
    private static final String STRUCTURAL_CONTEXT_LOG = "Structural context extracted, length=%s";
    private static final String CREATING_REQUEST_LOG = "Creating test generation request";
    private static final String SENDING_REQUEST_LOG = "Sending test generation request";
    private static final String INVALID_RESPONSE_LOG = """
            Generate tests action stopped: responseSuccess=%s, blankTestCode=%s\
            """;
    private static final String MARKDOWN_FENCE_LOG =
            "Generate tests action stopped: generated test code contains markdown formatting";
    private static final String SYNTAX_ERROR_LOG =
            "Generate tests action stopped: generated Java test code contains syntax errors";
    private static final String STRUCTURAL_ERROR_LOG =
            "Generate tests action stopped: generated Java test code has no top-level type declaration";
    private static final String REFERENCE_ERROR_LOG =
            "Generate tests action stopped: generated Java test code contains an invalid selected-class reference";
    private static final String RESPONSE_PROCESSED_LOG = "Test generation response processed, testCodeLength=%s";
    private static final String ACTION_FAILED_LOG = "Generate tests action failed: %s";

    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideTestGenerationRequestFactory requestFactory = new JaideTestGenerationRequestFactory();
    private final JaideTestGenerationValidationService validationService =
            new JaideTestGenerationValidationService();
    private final JaideTestGenerationSourceValidationService sourceValidationService =
            new JaideTestGenerationSourceValidationService();
    private final JaideStructuralContextExtractor structuralContextExtractor = new JaideStructuralContextExtractor();
    private final JaideTestGenerationConsentService consentService = new JaideTestGenerationConsentService();

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        LOG.info(ACTION_STARTED_LOG);
        final JaideEditorContext context = contextExtractor.extract(event);
        if (context == null) {
            LOG.warn(NO_SELECTED_CODE_LOG);
            notificationService.showWarning(event.getProject(), JaideNotificationMessages.SELECT_CODE_FIRST);
            return;
        }
        if (!consentService.confirm(event.getProject())) {
            LOG.info(CONSENT_REJECTED_LOG);
            return;
        }

        LOG.info(CONTEXT_EXTRACTED_LOG.formatted(
                context.fileName(), context.selectedCode().length(), context.lineStart(), context.lineEnd()
        ));

        new Task.Backgroundable(event.getProject(), JaideConstants.GENERATE_TESTS_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                executeTestGeneration(event, context);
            }
        }.queue();
    }

    private void executeTestGeneration(AnActionEvent event, JaideEditorContext context) {
        try {
            final JaideTestGenerationResponse response = requestGeneratedTests(event, context);
            final JaideTestGenerationResult result = response.testResult();
            final boolean blankTestCode = result == null || validationService.isBlankTestCode(result.testCode());

            if (!response.success() || blankTestCode) {
                LOG.warn(INVALID_RESPONSE_LOG.formatted(response.success(), blankTestCode));
                notificationService.showWarning(
                        event.getProject(),
                        response.success() ? JaideNotificationMessages.EMPTY_GENERATED_TEST_RECEIVED :
                                JaideNotificationMessages.TEST_GENERATION_RESPONSE_NOT_STRUCTURED
                );
                return;
            }

            if (rejectInvalidTest(event, context, result.testCode())) {
                return;
            }

            storeAndShowGeneratedTest(event, result);
        } catch (Exception ex) {
            LOG.warn(ACTION_FAILED_LOG.formatted(ex.getMessage()), ex);
            notificationService.showError(event.getProject(), errorMessageBuilder.build(ex));
        }
    }

    private JaideTestGenerationResponse requestGeneratedTests(
            AnActionEvent event,
            JaideEditorContext context
    ) throws IOException, InterruptedException {

        LOG.info(EXTRACTING_CONTEXT_LOG);
        final String structuralContext = structuralContextExtractor.extract(
                event.getProject(), context.document(), context.selectionStart(), context.selectionEnd()
        );
        LOG.info(STRUCTURAL_CONTEXT_LOG.formatted(structuralContext.length()));
        LOG.info(CREATING_REQUEST_LOG);
        final JaideTestGenerationRequest request = requestFactory.create(context, structuralContext);
        LOG.info(SENDING_REQUEST_LOG);
        return JaideBackendClient.getInstance().generateTests(request);
    }

    private boolean rejectInvalidTest(AnActionEvent event, JaideEditorContext context, String testCode) {
        if (validationService.hasMarkdownCodeFence(testCode)) {
            notifyRejectedTest(event, MARKDOWN_FENCE_LOG, JaideNotificationMessages.INVALID_GENERATED_TEST_FORMAT);
            return true;
        }

        if (sourceValidationService.hasSyntaxErrors(event.getProject(), context.sourceLanguage(), testCode)) {
            notifyRejectedTest(event, SYNTAX_ERROR_LOG, JaideNotificationMessages.INVALID_GENERATED_TEST_SYNTAX);
            return true;
        }

        if (sourceValidationService.hasStructuralErrors(event.getProject(), context.sourceLanguage(), testCode)) {
            notifyRejectedTest(event, STRUCTURAL_ERROR_LOG, JaideNotificationMessages.INVALID_GENERATED_TEST_STRUCTURE);
            return true;
        }

        if (sourceValidationService.hasSelectedClassReferenceErrors(
                event.getProject(), context.document(), context.selectionStart(), context.sourceLanguage(), testCode
        )) {
            notifyRejectedTest(event, REFERENCE_ERROR_LOG, JaideNotificationMessages.INVALID_GENERATED_TEST_REFERENCE);
            return true;
        }
        return false;
    }

    private void notifyRejectedTest(AnActionEvent event, String logMessage, String notificationMessage) {
        LOG.warn(logMessage);
        notificationService.showWarning(event.getProject(), notificationMessage);
    }

    private void storeAndShowGeneratedTest(AnActionEvent event, JaideTestGenerationResult result) {
        final Project project = event.getProject();
        if (project == null || project.isDisposed()) {
            return;
        }

        JaideTestGenerationState.getInstance(project).setLatestGeneratedTest(
                new JaideLastGeneratedTest(result.testCode())
        );
        LOG.info(RESPONSE_PROCESSED_LOG.formatted(getLength(result.testCode())));
        toolWindowService.open(event.getProject());
        JaideToolWindowFactory.updateTestGeneration(event.getProject(), result);
    }

    private static int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
