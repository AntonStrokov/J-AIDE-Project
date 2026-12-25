package com.antonstrokov.jaide.plugin;

import com.antonstrokov.jaide.plugin.client.JaideBackendClient;
import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.context.JaideEditorContext;
import com.antonstrokov.jaide.plugin.context.JaideEditorContextExtractor;
import com.antonstrokov.jaide.plugin.dto.improve.JaideImproveRequest;
import com.antonstrokov.jaide.plugin.dto.improve.JaideImprovement;
import com.antonstrokov.jaide.plugin.error.JaideErrorMessageBuilder;
import com.antonstrokov.jaide.plugin.factory.improve.JaideImproveRequestFactory;
import com.antonstrokov.jaide.plugin.notification.JaideNotificationService;
import com.antonstrokov.jaide.plugin.service.JaideChangeVerificationResult;
import com.antonstrokov.jaide.plugin.service.JaideImprovementIndentationService;
import com.antonstrokov.jaide.plugin.service.JaideImprovementSemanticValidationService;
import com.antonstrokov.jaide.plugin.service.JaideImprovementValidationService;
import com.antonstrokov.jaide.plugin.state.JaideImprovementState;
import com.antonstrokov.jaide.plugin.state.JaideLastImprovement;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowFactory;
import com.antonstrokov.jaide.plugin.ui.JaideToolWindowService;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiJavaFile;
import org.jetbrains.annotations.NotNull;

public class ImproveSelectedCodeAction extends AbstractJaideSelectedCodeAction {

    private static final Logger LOG = Logger.getInstance(ImproveSelectedCodeAction.class);
    private static final String ACTION_STARTED_LOG = "Improve selected code action started";
    private static final String NO_SELECTED_CODE_LOG = "Improve action stopped: no selected code";
    private static final String CONTEXT_EXTRACTED_LOG = """
            Improve context extracted, fileName=%s, selectedCodeLength=%s, lineStart=%s, lineEnd=%s\
            """;
    private static final String CREATING_REQUEST_LOG = "Creating improve request";
    private static final String SENDING_REQUEST_LOG = "Sending improve request";
    private static final String RESPONSE_PROCESSED_LOG = "Improve response processed, improvedCodeLength=%s";
    private static final String BLANK_IMPROVEMENT_LOG = "Improve action stopped: blank improved code detected";
    private static final String NO_OP_IMPROVEMENT_LOG = """
            Improve action stopped: no-op improvement detected, selectedCodeLength=%s, improvedCodeLength=%s\
            """;
    private static final String MARKDOWN_FENCE_LOG = """
            Improve action stopped: markdown code fence detected in improved code, improvedCodeLength=%s\
            """;
    private static final String MISSING_CHANGES_LOG = """
            Improve action stopped: missing change descriptions, improvedCodeLength=%s\
            """;
    private static final String VERIFICATION_RESULT_LOG = "Improve semantic verification result=%s";
    private static final String STORING_IMPROVEMENT_LOG = "Storing latest improvement";
    private static final String IMPROVEMENT_STORED_LOG = "Latest improvement stored, updating tool window";
    private static final String TOOL_WINDOW_UPDATED_LOG = "Improve tool window updated";
    private static final String ACTION_FAILED_LOG = "Improve action failed: %s";

    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideImproveRequestFactory requestFactory = new JaideImproveRequestFactory();
    private final JaideImprovementValidationService validationService = new JaideImprovementValidationService();
    private final JaideImprovementSemanticValidationService semanticValidationService =
            new JaideImprovementSemanticValidationService();
    private final JaideImprovementIndentationService indentationService = new JaideImprovementIndentationService();

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        LOG.info(ACTION_STARTED_LOG);
        final JaideEditorContext context = contextExtractor.extract(event);
        if (context == null) {
            LOG.warn(NO_SELECTED_CODE_LOG);
            notificationService.showWarning(
                    event.getProject(), JaideNotificationMessages.SELECT_CODE_FIRST
            );
            return;
        }

        final boolean javaSource = event.getData(CommonDataKeys.PSI_FILE) instanceof PsiJavaFile;
        LOG.info(CONTEXT_EXTRACTED_LOG.formatted(
                context.fileName(), context.selectedCode().length(), context.lineStart(), context.lineEnd()
        ));

        new Task.Backgroundable(event.getProject(), JaideConstants.IMPROVE_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                executeImprove(event, context, javaSource);
            }
        }.queue();
    }

    private void executeImprove(AnActionEvent event, JaideEditorContext context, boolean javaSource) {
        try {
            LOG.info(CREATING_REQUEST_LOG);
            final JaideImproveRequest request = requestFactory.create(context);
            LOG.info(SENDING_REQUEST_LOG);
            final JaideImprovement rawImprovement = JaideBackendClient.getInstance().improve(request);
            LOG.info(RESPONSE_PROCESSED_LOG.formatted(getLength(rawImprovement.improvedCode())));

            if (validationService.isBlankImprovedCode(rawImprovement.improvedCode())) {
                LOG.warn(BLANK_IMPROVEMENT_LOG);
                notificationService.showWarning(
                        event.getProject(),
                        JaideNotificationMessages.EMPTY_IMPROVEMENT_RECEIVED
                );
                return;
            }

            final JaideImprovement improvement = alignImprovement(context, rawImprovement);
            if (rejectImprovement(event, context, improvement)) {
                return;
            }

            final JaideChangeVerificationResult verificationResult = verifyImprovement(
                    event, context, improvement, javaSource
            );
            LOG.info(VERIFICATION_RESULT_LOG.formatted(verificationResult));
            storeAndShowImprovement(event, context, improvement, verificationResult);
        } catch (Exception ex) {
            LOG.warn(ACTION_FAILED_LOG.formatted(ex.getMessage()), ex);
            notificationService.showError(event.getProject(), errorMessageBuilder.build(ex));
        }
    }

    private JaideImprovement alignImprovement(JaideEditorContext context, JaideImprovement improvement) {
        final String alignedCode = indentationService.alignWithSelection(
                context.selectedCode(), improvement.improvedCode()
        );
        if (alignedCode.equals(improvement.improvedCode())) {
            return improvement;
        }

        return new JaideImprovement(
                improvement.summary(), alignedCode, improvement.changes(), improvement.changeFacts(),
                improvement.riskHint(), improvement.confidence()
        );
    }

    private boolean rejectImprovement(AnActionEvent event, JaideEditorContext context, JaideImprovement improvement) {
        if (validationService.isNoOpImprovement(context.selectedCode(), improvement.improvedCode())) {
            LOG.warn(NO_OP_IMPROVEMENT_LOG.formatted(
                    context.selectedCode().length(), getLength(improvement.improvedCode())
            ));
            notificationService.showWarning(event.getProject(), JaideNotificationMessages.NO_MEANINGFUL_CODE_CHANGES);
            return true;
        }

        if (validationService.hasMarkdownCodeFence(improvement.improvedCode())) {
            LOG.warn(MARKDOWN_FENCE_LOG.formatted(getLength(improvement.improvedCode())));
            notificationService.showWarning(event.getProject(), JaideNotificationMessages.INVALID_IMPROVEMENT_FORMAT);
            return true;
        }

        if (validationService.hasNoChangeDescriptions(improvement.changes())) {
            LOG.warn(MISSING_CHANGES_LOG.formatted(getLength(improvement.improvedCode())));
            notificationService.showWarning(
                    event.getProject(), JaideNotificationMessages.MISSING_IMPROVEMENT_CHANGE_DESCRIPTIONS
            );
            return true;
        }
        return false;
    }

    private JaideChangeVerificationResult verifyImprovement(
            AnActionEvent event,
            JaideEditorContext context,
            JaideImprovement improvement,
            boolean javaSource
    ) {
        if (!javaSource) {
            return JaideChangeVerificationResult.NOT_VERIFIABLE;
        }

        return semanticValidationService.verifyJavaChangeFacts(
                event.getProject(), context.selectedCode(), improvement.improvedCode(), improvement.changeFacts()
        );
    }

    private void storeAndShowImprovement(
            AnActionEvent event,
            JaideEditorContext context,
            JaideImprovement improvement,
            JaideChangeVerificationResult verificationResult
    ) {
        LOG.info(STORING_IMPROVEMENT_LOG);
        final Project project = event.getProject();
        if (project == null || project.isDisposed()) {
            return;
        }

        JaideImprovementState.getInstance(project).setLatestImprovement(new JaideLastImprovement(
                context.selectedCode(), improvement.improvedCode(), context.fileName(), context.projectName(),
                context.moduleName(), context.selectionStart(), context.selectionEnd(), context.document()
        ));
        LOG.info(IMPROVEMENT_STORED_LOG);
        toolWindowService.open(event.getProject());
        JaideToolWindowFactory.updateImprovement(
                event.getProject(), improvement, context.selectedCode(), verificationResult
        );
        LOG.info(TOOL_WINDOW_UPDATED_LOG);
    }

    private static int getLength(String value) {
        return value == null ? 0 : value.length();
    }
}
