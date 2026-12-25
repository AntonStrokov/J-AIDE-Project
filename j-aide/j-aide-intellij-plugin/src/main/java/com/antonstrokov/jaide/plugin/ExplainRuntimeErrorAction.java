package com.antonstrokov.jaide.plugin;

import com.antonstrokov.jaide.plugin.client.JaideBackendClient;
import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplainRequest;
import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplanation;
import com.antonstrokov.jaide.plugin.error.JaideErrorMessageBuilder;
import com.antonstrokov.jaide.plugin.factory.error.JaideErrorExplainRequestFactory;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInput;
import com.antonstrokov.jaide.plugin.model.JaideRuntimeErrorInputSource;
import com.antonstrokov.jaide.plugin.notification.JaideNotificationService;
import com.antonstrokov.jaide.plugin.service.JaideRuntimeErrorInputExtractor;
import com.antonstrokov.jaide.plugin.service.JaideRuntimeErrorInputValidationService;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowFactory;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowService;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import org.jetbrains.annotations.NotNull;

public class ExplainRuntimeErrorAction extends AnAction {

    private static final Logger LOG = Logger.getInstance(ExplainRuntimeErrorAction.class);
    private static final String ACTION_STARTED_LOG = "Explain runtime error action started";
    private static final String NO_ERROR_INPUT_LOG =
            "Explain runtime error action stopped: no selected error text and clipboard is empty";
    private static final String INVALID_ERROR_INPUT_LOG = """
            Explain runtime error action stopped: input does not look like error text, source=%s, textLength=%s\
            """;
    private static final String INPUT_EXTRACTED_LOG = """
            Runtime error input extracted, source=%s, fileName=%s, \
            errorTextLength=%s, lineStart=%s, lineEnd=%s\
            """;
    private static final String CREATING_REQUEST_LOG = "Creating explain runtime error request";
    private static final String SENDING_REQUEST_LOG = "Sending explain runtime error request";
    private static final String RESPONSE_PROCESSED_LOG =
            "Explain runtime error response processed, updating tool window";
    private static final String TOOL_WINDOW_UPDATED_LOG = "Explain runtime error tool window updated";
    private static final String ACTION_FAILED_LOG = "Explain runtime error action failed: %s";

    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideRuntimeErrorInputValidationService inputValidationService =
            new JaideRuntimeErrorInputValidationService();
    private final JaideRuntimeErrorInputExtractor inputExtractor = new JaideRuntimeErrorInputExtractor();
    private final JaideErrorExplainRequestFactory requestFactory = new JaideErrorExplainRequestFactory();

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        LOG.info(ACTION_STARTED_LOG);
        final JaideRuntimeErrorInput errorInput = inputExtractor.extract(event);
        if (errorInput == null) {
            LOG.warn(NO_ERROR_INPUT_LOG);
            notificationService.showWarning(
                    event.getProject(), JaideNotificationMessages.SELECT_ERROR_TEXT_OR_COPY_STACK_TRACE_FIRST
            );
            return;
        }
        if (rejectNonErrorText(event, errorInput)) {
            return;
        }

        LOG.info(INPUT_EXTRACTED_LOG.formatted(
                errorInput.source(), errorInput.fileName(), errorInput.errorText().length(),
                errorInput.lineStart(), errorInput.lineEnd()
        ));

        new Task.Backgroundable(event.getProject(), JaideConstants.EXPLAIN_ERROR_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                executeExplainError(event, errorInput);
            }
        }.queue();
    }

    private boolean rejectNonErrorText(AnActionEvent event, JaideRuntimeErrorInput errorInput) {
        if (errorInput.source() == JaideRuntimeErrorInputSource.CONSOLE_SELECTION ||
                inputValidationService.looksLikeErrorText(errorInput.errorText())) {
            return false;
        }

        LOG.warn(INVALID_ERROR_INPUT_LOG.formatted(errorInput.source(), errorInput.errorText().length()));
        notificationService.showWarning(
                event.getProject(), JaideNotificationMessages.USE_EXPLAIN_SELECTED_CODE_FOR_SOURCE_CODE
        );
        return true;
    }

    private void executeExplainError(AnActionEvent event, JaideRuntimeErrorInput errorInput) {
        try {
            LOG.info(CREATING_REQUEST_LOG);
            final JaideErrorExplainRequest request = requestFactory.create(errorInput);
            LOG.info(SENDING_REQUEST_LOG);

            final JaideErrorExplanation errorExplanation = JaideBackendClient.getInstance().explainError(request);
            LOG.info(RESPONSE_PROCESSED_LOG);
            toolWindowService.open(event.getProject());
            JaideToolWindowFactory.updateErrorExplanation(event.getProject(), errorExplanation);
            LOG.info(TOOL_WINDOW_UPDATED_LOG);
        } catch (Exception ex) {
            LOG.warn(ACTION_FAILED_LOG.formatted(ex.getMessage()), ex);
            notificationService.showError(event.getProject(), errorMessageBuilder.build(ex));
        }
    }
}
