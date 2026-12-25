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
    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideExplainRequestFactory requestFactory = new JaideExplainRequestFactory();

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        LOG.info("Explain selected code action started");

        final JaideEditorContext context = contextExtractor.extract(e);

        if (context == null) {
            LOG.warn("Explain action stopped: no selected code");
            notificationService.showWarning(e.getProject(), JaideNotificationMessages.SELECT_CODE_FIRST);
            return;
        }

        LOG.info("Explain context extracted, fileName=" + context.fileName() +
                ", selectedCodeLength=" + context.selectedCode().length() +
                ", lineStart=" + context.lineStart() +
                ", lineEnd=" + context.lineEnd());

        new Task.Backgroundable(e.getProject(), JaideConstants.EXPLAIN_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    LOG.info("Creating explain request");

                    final JaideExplainRequest request = requestFactory.create(context);

                    LOG.info("Explain request created, mode=" + request.mode());
                    LOG.info("Sending explain request");

                    final JaideExplanation explanation = JaideBackendClient.getInstance().explain(request);

                    LOG.info("Explain response processed, updating tool window");

                    toolWindowService.open(e.getProject());
                    JaideToolWindowFactory.updateExplanation(
                            e.getProject(),
                            explanation
                    );

                    LOG.info("Explain tool window updated");

                } catch (Exception ex) {
                    LOG.warn("Explain action failed: " + ex.getMessage(), ex);

                    notificationService.showError(
                            e.getProject(),
                            errorMessageBuilder.build(ex)
                    );
                }
            }
        }.queue();
    }
}
