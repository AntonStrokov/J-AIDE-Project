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
import com.intellij.psi.PsiJavaFile;
import org.jetbrains.annotations.NotNull;

public class ImproveSelectedCodeAction extends AbstractJaideSelectedCodeAction {
    private static final Logger LOG = Logger.getInstance(ImproveSelectedCodeAction.class);
    private final JaideEditorContextExtractor contextExtractor = new JaideEditorContextExtractor();
    private final JaideErrorMessageBuilder errorMessageBuilder = new JaideErrorMessageBuilder();
    private final JaideNotificationService notificationService = new JaideNotificationService();
    private final JaideToolWindowService toolWindowService = new JaideToolWindowService();
    private final JaideImproveRequestFactory requestFactory = new JaideImproveRequestFactory();
    private final JaideImprovementValidationService validationService = new JaideImprovementValidationService();
    private final JaideImprovementSemanticValidationService semanticValidationService =
            new JaideImprovementSemanticValidationService();
    private final JaideImprovementIndentationService indentationService =
            new JaideImprovementIndentationService();

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        LOG.info("Improve selected code action started");

        final JaideEditorContext context = contextExtractor.extract(e);

        if (context == null) {
            LOG.warn("Improve action stopped: no selected code");
            notificationService.showWarning(e.getProject(), JaideNotificationMessages.SELECT_CODE_FIRST);
            return;
        }

        final boolean javaSource =
                e.getData(CommonDataKeys.PSI_FILE) instanceof PsiJavaFile;

        LOG.info("Improve context extracted, fileName=" + context.fileName() +
                ", selectedCodeLength=" + context.selectedCode().length() +
                ", lineStart=" + context.lineStart() +
                ", lineEnd=" + context.lineEnd());

        new Task.Backgroundable(e.getProject(), JaideConstants.IMPROVE_TASK_TITLE, false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    LOG.info("Creating improve request");

                    final JaideImproveRequest request = requestFactory.create(context);

                    LOG.info("Sending improve request");

                    JaideImprovement improvement = JaideBackendClient.getInstance().improve(request);

                    LOG.info("Improve response processed, improvedCodeLength=" +
                            getLength(improvement.improvedCode()));

                    if (validationService.isBlankImprovedCode(improvement.improvedCode())) {
                        LOG.warn("Improve action stopped: blank improved code detected");

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.EMPTY_IMPROVEMENT_RECEIVED
                        );

                        return;
                    }

                    final String alignedCode = indentationService.alignWithSelection(
                            context.selectedCode(),
                            improvement.improvedCode()
                    );

                    if (!alignedCode.equals(improvement.improvedCode())) {
                        improvement = new JaideImprovement(
                                improvement.summary(),
                                alignedCode,
                                improvement.changes(),
                                improvement.changeFacts(),
                                improvement.riskHint(),
                                improvement.confidence()
                        );
                    }

                    if (validationService.isNoOpImprovement(context.selectedCode(), improvement.improvedCode())) {
                        LOG.warn("Improve action stopped: no-op improvement detected, selectedCodeLength=" +
                                context.selectedCode().length() +
                                ", improvedCodeLength=" + getLength(improvement.improvedCode()));

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.NO_MEANINGFUL_CODE_CHANGES
                        );

                        return;
                    }

                    if (validationService.hasMarkdownCodeFence(improvement.improvedCode())) {
                        LOG.warn(
                                "Improve action stopped: markdown code fence detected in improved code, " +
                                        "improvedCodeLength=" +
                                        getLength(improvement.improvedCode()));

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.INVALID_IMPROVEMENT_FORMAT
                        );

                        return;
                    }

                    if (validationService.hasNoChangeDescriptions(improvement.changes())) {
                        LOG.warn("Improve action stopped: missing change descriptions, improvedCodeLength=" +
                                getLength(improvement.improvedCode()));

                        notificationService.showWarning(
                                e.getProject(),
                                JaideNotificationMessages.MISSING_IMPROVEMENT_CHANGE_DESCRIPTIONS
                        );

                        return;
                    }

                    final JaideChangeVerificationResult verificationResult =
                            javaSource ?
                                    semanticValidationService.verifyJavaChangeFacts(
                                    e.getProject(),
                                    context.selectedCode(),
                                    improvement.improvedCode(),
                                    improvement.changeFacts()
                            ) :
                                    JaideChangeVerificationResult.NOT_VERIFIABLE;

                    LOG.info(
                            "Improve semantic verification result=" +
                                    verificationResult
                    );

                    LOG.info("Storing latest improvement");

                    final var project = e.getProject();

                    if (project == null || project.isDisposed()) {
                        return;
                    } else {
                        JaideImprovementState.getInstance(project).setLatestImprovement(
                                new JaideLastImprovement(
                                        context.selectedCode(),
                                        improvement.improvedCode(),
                                        context.fileName(),
                                        context.projectName(),
                                        context.moduleName(),
                                        context.selectionStart(),
                                        context.selectionEnd(),
                                        context.document()
                                )
                        );
                    }

                    LOG.info("Latest improvement stored, updating tool window");

                    toolWindowService.open(e.getProject());

                    JaideToolWindowFactory.updateImprovement(
                            e.getProject(),
                            improvement,
                            context.selectedCode(),
                            verificationResult
                    );

                    LOG.info("Improve tool window updated");

                } catch (Exception ex) {
                    LOG.warn("Improve action failed: " + ex.getMessage(), ex);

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
