package com.antonstrokov.jaide.plugin.ui;

import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.antonstrokov.jaide.plugin.dto.error.JaideErrorExplanation;
import com.antonstrokov.jaide.plugin.dto.explain.JaideExplanation;
import com.antonstrokov.jaide.plugin.dto.health.JaideHealthResponse;
import com.antonstrokov.jaide.plugin.dto.improve.JaideImprovement;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationResult;
import com.antonstrokov.jaide.plugin.notification.JaideNotificationService;
import com.antonstrokov.jaide.plugin.service.JaideAiSetupCheckService;
import com.antonstrokov.jaide.plugin.service.JaideChangeVerificationResult;
import com.antonstrokov.jaide.plugin.service.JaideCopyGeneratedTestCodeService;
import com.antonstrokov.jaide.plugin.service.JaideCopyImprovedCodeService;
import com.antonstrokov.jaide.plugin.service.JaideTestGenerationConsentService;
import com.antonstrokov.jaide.plugin.service.JaideToolWindowActionsService;
import com.antonstrokov.jaide.plugin.ui.error.JaideErrorExplanationPreviewPanel;
import com.antonstrokov.jaide.plugin.ui.explain.JaideExplanationPreviewPanel;
import com.antonstrokov.jaide.plugin.ui.health.JaideAiHealthPreviewPanel;
import com.antonstrokov.jaide.plugin.ui.improve.JaideImprovePreviewPanel;
import com.antonstrokov.jaide.plugin.ui.layout.JaideWrapLayout;
import com.antonstrokov.jaide.plugin.ui.settings.JaideExplainModeSelectorPanel;
import com.antonstrokov.jaide.plugin.ui.tests.JaideTestGenerationPreviewPanel;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class JaideToolWindowFactory implements ToolWindowFactory {
    private static final JaideCopyImprovedCodeService COPY_IMPROVED_CODE_SERVICE = new JaideCopyImprovedCodeService();
    private static final JaideCopyGeneratedTestCodeService COPY_GENERATED_TEST_CODE_SERVICE =
            new JaideCopyGeneratedTestCodeService();
    private static final JaideToolWindowAutoHideService AUTO_HIDE_SERVICE = new JaideToolWindowAutoHideService();
    private static final JaideToolWindowActionsService TOOL_WINDOW_ACTIONS_SERVICE =
            new JaideToolWindowActionsService();
    private static final JaideAiSetupCheckService AI_SETUP_CHECK_SERVICE =
            new JaideAiSetupCheckService();
    private final JaideTestGenerationConsentService testGenerationConsentService =
            new JaideTestGenerationConsentService();
    private final JaideNotificationService notificationService =
            new JaideNotificationService();

    public static void updateExplanation(
            Project project,
            JaideExplanation explanation
    ) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showExplanation(explanation)
        );
    }

    public static void updateErrorExplanation(
            Project project,
            JaideErrorExplanation errorExplanation
    ) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showErrorExplanation(errorExplanation)
        );
    }

    public static void updateImprovement(
            Project project,
            JaideImprovement improvement,
            String originalCode,
            JaideChangeVerificationResult verificationResult
    ) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showImprovement(
                                improvement,
                                originalCode,
                                verificationResult
                        )
        );
    }

    public static void updateTestGeneration(
            Project project,
            JaideTestGenerationResult testGenerationResult
    ) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showTestGeneration(testGenerationResult)
        );
    }

    public static void updateAiHealthLoading(Project project) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showAiHealthLoading()
        );
    }

    public static void updateAiHealth(
            Project project,
            JaideHealthResponse healthResponse,
            Runnable retryAction
    ) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showAiHealth(
                                healthResponse,
                                retryAction
                        )
        );
    }

    public static void updateAiHealthError(
            Project project,
            String message,
            Runnable retryAction
    ) {
        ApplicationManager.getApplication().invokeLater(() ->
                project.getService(JaideToolWindowController.class)
                        .showAiHealthError(
                                message,
                                retryAction
                        )
        );
    }

    public static boolean isShowingErrorExplanation(Project project) {
        if (project == null) {
            return false;
        }

        return project.getService(JaideToolWindowController.class)
                .isShowingErrorExplanation();
    }

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {

        final JaideToolWindowController controller =
                project.getService(JaideToolWindowController.class);

        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        final JaideExplainModeSelectorPanel explainModeSelectorPanel =
                new JaideExplainModeSelectorPanel();
        explainModeSelectorPanel.setVisible(false);
        final JPanel headerPanel = new JPanel(new BorderLayout());

        final JButton checkAiSetupButton =
                JaideActionButtonFactory.create(
                        JaideUiLabels.CHECK_AI_SETUP_BUTTON
                );

        checkAiSetupButton.addActionListener(
                event -> AI_SETUP_CHECK_SERVICE.check(project)
        );

        final JButton revokeTestApprovalButton =
                JaideActionButtonFactory.create(
                        JaideUiLabels.REVOKE_TEST_GENERATION_APPROVAL_BUTTON
                );

        revokeTestApprovalButton.addActionListener(event -> {
            testGenerationConsentService.revoke(project);
            notificationService.showInfo(
                    project,
                    JaideNotificationMessages.TEST_GENERATION_CONSENT_REVOKED
            );
        });

        final JPanel headerButtonPanel =
                new JPanel(new JaideWrapLayout(FlowLayout.CENTER, 8, 6));

        headerButtonPanel.add(checkAiSetupButton);
        headerButtonPanel.add(revokeTestApprovalButton);

        headerPanel.add(headerButtonPanel, BorderLayout.NORTH);
        headerPanel.add(explainModeSelectorPanel, BorderLayout.CENTER);

        panel.add(headerPanel, BorderLayout.NORTH);

        final JPanel actionsPanel = new JPanel(
                new JaideWrapLayout(
                        FlowLayout.LEFT,
                        8,
                        6
                )
        );
        actionsPanel.setVisible(false);


        final JButton showDiffButton =
                JaideActionButtonFactory.create(
                        JaideUiLabels.SHOW_DIFF_BUTTON
                );
        showDiffButton.addActionListener(
                event -> TOOL_WINDOW_ACTIONS_SERVICE.showLatestImprovementDiff(project)
        );

        final JButton applyButton =
                JaideActionButtonFactory.create(
                        JaideUiLabels.APPLY_BUTTON
                );
        applyButton.addActionListener(
                event -> TOOL_WINDOW_ACTIONS_SERVICE.applyLatestImprovement(project)
        );

        final JButton copyCodeButton =
                JaideActionButtonFactory.create(
                        JaideUiLabels.COPY_IMPROVED_CODE_BUTTON
                );
        copyCodeButton.addActionListener(event -> {
            if (controller.isShowingTestGeneration()) {
                COPY_GENERATED_TEST_CODE_SERVICE.copyLatestGeneratedTestCode(project);
                return;
            }

            COPY_IMPROVED_CODE_SERVICE.copyLatestImprovedCode(project);
        });

        final JButton backToCodeButton =
                JaideActionButtonFactory.create(
                        JaideUiLabels.BACK_TO_CODE_BUTTON
                );
        backToCodeButton.addActionListener(
                event -> TOOL_WINDOW_ACTIONS_SERVICE.backToCode(project)
        );

        controller.bindActionControls(
                actionsPanel,
                explainModeSelectorPanel,
                showDiffButton,
                applyButton,
                copyCodeButton,
                backToCodeButton
        );

        actionsPanel.add(showDiffButton);
        actionsPanel.add(applyButton);
        actionsPanel.add(copyCodeButton);
        actionsPanel.add(backToCodeButton);

        panel.add(actionsPanel, BorderLayout.SOUTH);

        final JPanel previewContainer = new JPanel(new BorderLayout());

        final JaideEmptyStatePanel emptyStatePanel =
                new JaideEmptyStatePanel(
                        () -> TOOL_WINDOW_ACTIONS_SERVICE.backToCode(project)
                );

        final JaideImprovePreviewPanel improvePreviewPanel =
                new JaideImprovePreviewPanel(project, "");
        final JaideExplanationPreviewPanel explanationPreviewPanel =
                new JaideExplanationPreviewPanel("");
        final JaideErrorExplanationPreviewPanel errorExplanationPreviewPanel =
                new JaideErrorExplanationPreviewPanel();
        final JaideTestGenerationPreviewPanel testGenerationPreviewPanel =
                new JaideTestGenerationPreviewPanel(project);
        final JaideAiHealthPreviewPanel aiHealthPreviewPanel =
                new JaideAiHealthPreviewPanel();

        previewContainer.add(emptyStatePanel, BorderLayout.CENTER);

        controller.bindPreviewControls(
                previewContainer,
                improvePreviewPanel,
                explanationPreviewPanel,
                errorExplanationPreviewPanel,
                testGenerationPreviewPanel,
                aiHealthPreviewPanel
        );

        panel.add(previewContainer, BorderLayout.CENTER);

        final Content content = ContentFactory.getInstance().createContent(panel, "", false);
        toolWindow.getContentManager().addContent(content);

        AUTO_HIDE_SERVICE.register(project, toolWindow);
    }
}
