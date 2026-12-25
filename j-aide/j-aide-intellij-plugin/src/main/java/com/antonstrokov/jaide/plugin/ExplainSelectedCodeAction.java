package com.antonstrokov.jaide.plugin;

import com.antonstrokov.jaide.plugin.client.JaideBackendClient;
import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.context.JaideEditorContext;
import com.antonstrokov.jaide.plugin.context.JaideEditorContextExtractor;
import com.antonstrokov.jaide.plugin.dto.explain.JaideExplainRequest;
import com.antonstrokov.jaide.plugin.dto.explain.JaideExplanation;
import com.antonstrokov.jaide.plugin.error.JaideErrorMessageBuilder;
import com.antonstrokov.jaide.plugin.factory.explain.JaideExplainRequestFactory;
import com.antonstrokov.jaide.plugin.notification.JaideNotificationService;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowFactory;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import org.jetbrains.annotations.NotNull;

public class ExplainSelectedCodeAction extends AbstractJaideSelectedCodeAction {

    private static final Logger LOG = Logger.getInstance(ExplainSelectedCodeAction.class);
    private static final String ACTION_STARTED_LOG = "Explain selected code action started";
    private static final String NO_SELECTED_CODE_LOG = "Explain action stopped: no selected code";
    private static final String CONTEXT_EXTRACTED_LOG = """
            Explain context extracted, fileName=%s, selectedCodeLength=%s, lineStart=%s, lineEnd=%s\
            """;
    private static final String CREATING_REQUEST_LOG = "Creating explain request";
    private static final String REQUEST_CREATED_LOG = "Explain request created, mode=%s";
    private static final String SENDING_REQUEST_LOG = "Sending explain request";
    private static final String RESPONSE_PROCESSED_LOG = "Explain response processed, updating tool window";
    private static final String TOOL_WINDOW_UPDATED_LOG = "Explain tool window updated";
    private static final String ACTION_FAILED_LOG = "Explain action failed: %s";

    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideExplainRequestFactory requestFactory = new JaideExplainRequestFactory();

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        LOG.info(ACTION_STARTED_LOG);
        final JaideEditorContext context = contextExtractor.extract(event);
        if (context == null) {
            LOG.warn(NO_SELECTED_CODE_LOG);
            notificationService.showWarning(event.getProject(), JaideNotificationMessages.SELECT_CODE_FIRST);
            return;
        }

        LOG.info(CONTEXT_EXTRACTED_LOG.formatted(
                context.fileName(), context.selectedCode().length(), context.lineStart(), context.lineEnd()
        ));

        new Task.Backgroundable(event.getProject(), JaideConstants.EXPLAIN_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                executeExplain(event, context);
            }
        }.queue();
    }

    private void executeExplain(AnActionEvent event, JaideEditorContext context) {
        try {
            LOG.info(CREATING_REQUEST_LOG);
            final JaideExplainRequest request = requestFactory.create(context);
            LOG.info(REQUEST_CREATED_LOG.formatted(request.mode()));
            LOG.info(SENDING_REQUEST_LOG);

            final JaideExplanation explanation = JaideBackendClient.getInstance().explain(request);
            LOG.info(RESPONSE_PROCESSED_LOG);
            toolWindowService.open(event.getProject());
            JaideToolWindowFactory.updateExplanation(event.getProject(), explanation);
            LOG.info(TOOL_WINDOW_UPDATED_LOG);
        } catch (Exception ex) {
            LOG.warn(ACTION_FAILED_LOG.formatted(ex.getMessage()), ex);
            notificationService.showError(event.getProject(), errorMessageBuilder.build(ex));
        }
    }
}
