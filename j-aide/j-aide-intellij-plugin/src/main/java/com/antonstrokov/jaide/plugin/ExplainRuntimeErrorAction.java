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
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideRuntimeErrorInputValidationService inputValidationService =
            new JaideRuntimeErrorInputValidationService();
    private final JaideRuntimeErrorInputExtractor inputExtractor = new JaideRuntimeErrorInputExtractor();
    private final JaideErrorExplainRequestFactory requestFactory = new JaideErrorExplainRequestFactory();

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        LOG.info("Explain runtime error action started");

        final JaideRuntimeErrorInput errorInput = inputExtractor.extract(e);

        if (errorInput == null) {
            LOG.warn("Explain runtime error action stopped: no selected error text and clipboard is empty");
            notificationService.showWarning(
                    e.getProject(),
                    JaideNotificationMessages.SELECT_ERROR_TEXT_OR_COPY_STACK_TRACE_FIRST
            );
            return;
        }

        final boolean requiresTextValidation =
                errorInput.source() != JaideRuntimeErrorInputSource.CONSOLE_SELECTION;

        if (requiresTextValidation &&
                !inputValidationService.looksLikeErrorText(errorInput.errorText())) {
            LOG.warn("Explain runtime error action stopped: input does not look like error text, source=" +
                    errorInput.source() +
                    ", textLength=" + errorInput.errorText().length());

            notificationService.showWarning(
                    e.getProject(),
                    JaideNotificationMessages.USE_EXPLAIN_SELECTED_CODE_FOR_SOURCE_CODE
            );
            return;
        }

        LOG.info("Runtime error input extracted, source=" + errorInput.source() +
                ", fileName=" + errorInput.fileName() +
                ", errorTextLength=" + errorInput.errorText().length() +
                ", lineStart=" + errorInput.lineStart() +
                ", lineEnd=" + errorInput.lineEnd());

        new Task.Backgroundable(e.getProject(), JaideConstants.EXPLAIN_ERROR_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    LOG.info("Creating explain runtime error request");

                    final JaideErrorExplainRequest request = requestFactory.create(errorInput);

                    LOG.info("Sending explain runtime error request");

                    final JaideErrorExplanation errorExplanation =
                            JaideBackendClient.getInstance().explainError(request);

                    LOG.info("Explain runtime error response processed, updating tool window");

                    toolWindowService.open(e.getProject());
                    JaideToolWindowFactory.updateErrorExplanation(
                            e.getProject(),
                            errorExplanation
                    );

                    LOG.info("Explain runtime error tool window updated");

                } catch (Exception ex) {
                    LOG.warn("Explain runtime error action failed: " + ex.getMessage(), ex);

                    notificationService.showError(
                            e.getProject(),
                            errorMessageBuilder.build(ex)
                    );
                }
            }
        }.queue();
    }
}
