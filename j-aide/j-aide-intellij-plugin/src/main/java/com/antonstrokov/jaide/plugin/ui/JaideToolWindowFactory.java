package com.antonstrokov.jaide.plugin.ui;

import com.antonstrokov.jaide.plugin.config.JaideNotificationMessages;
import com.antonstrokov.jaide.plugin.config.JaidePreviewLayout;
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
import com.antonstrokov.jaide.plugin.ui.layout.JaideWrapLayout;
import com.antonstrokov.jaide.plugin.ui.settings.JaideExplainModeSelectorPanel;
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

    private static final String TOOL_WINDOW_TAB_TITLE = "";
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
        final JaideToolWindowController controller = project.getService(JaideToolWindowController.class);
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(
                JaidePreviewLayout.TOOL_WINDOW_PADDING,
                JaidePreviewLayout.TOOL_WINDOW_PADDING,
                JaidePreviewLayout.TOOL_WINDOW_PADDING,
                JaidePreviewLayout.TOOL_WINDOW_PADDING
        ));

        final JaideExplainModeSelectorPanel explainModeSelectorPanel = new JaideExplainModeSelectorPanel();
        explainModeSelectorPanel.setVisible(false);

        panel.add(createHeaderPanel(project, explainModeSelectorPanel), BorderLayout.NORTH);
        panel.add(createActionsPanel(project, controller, explainModeSelectorPanel), BorderLayout.SOUTH);
        panel.add(JaideToolWindowPreviewFactory.create(
                project, controller, () -> TOOL_WINDOW_ACTIONS_SERVICE.backToCode(project)
        ), BorderLayout.CENTER);

        final Content content = ContentFactory.getInstance().createContent(panel, TOOL_WINDOW_TAB_TITLE, false);
        toolWindow.getContentManager().addContent(content);
        AUTO_HIDE_SERVICE.register(project, toolWindow);
    }

    private JPanel createHeaderPanel(Project project, JaideExplainModeSelectorPanel explainModeSelectorPanel) {
        final JPanel headerPanel = new JPanel(new BorderLayout());
        final JButton checkAiSetupButton = createActionButton(
                JaideUiLabels.CHECK_AI_SETUP_BUTTON, () -> AI_SETUP_CHECK_SERVICE.check(project)
        );
        final JButton revokeTestApprovalButton = createActionButton(
                JaideUiLabels.REVOKE_TEST_GENERATION_APPROVAL_BUTTON, () -> revokeTestApproval(project)
        );
        final JPanel headerButtonPanel = new JPanel(new JaideWrapLayout(
                FlowLayout.CENTER,
                JaidePreviewLayout.TOOL_WINDOW_BUTTON_HORIZONTAL_GAP,
                JaidePreviewLayout.TOOL_WINDOW_BUTTON_VERTICAL_GAP
        ));
        headerButtonPanel.add(checkAiSetupButton);
        headerButtonPanel.add(revokeTestApprovalButton);

        headerPanel.add(headerButtonPanel, BorderLayout.NORTH);
        headerPanel.add(explainModeSelectorPanel, BorderLayout.CENTER);
        return headerPanel;
    }

    private void revokeTestApproval(Project project) {
        testGenerationConsentService.revoke(project);
        notificationService.showInfo(project, JaideNotificationMessages.TEST_GENERATION_CONSENT_REVOKED);
    }

    private static JPanel createActionsPanel(
            Project project,
            JaideToolWindowController controller,
            JaideExplainModeSelectorPanel explainModeSelectorPanel
    ) {
        final JPanel actionsPanel = new JPanel(new JaideWrapLayout(
                FlowLayout.LEFT,
                JaidePreviewLayout.TOOL_WINDOW_BUTTON_HORIZONTAL_GAP,
                JaidePreviewLayout.TOOL_WINDOW_BUTTON_VERTICAL_GAP
        ));
        actionsPanel.setVisible(false);

        final JButton showDiffButton = createActionButton(
                JaideUiLabels.SHOW_DIFF_BUTTON, () -> TOOL_WINDOW_ACTIONS_SERVICE.showLatestImprovementDiff(project)
        );
        final JButton applyButton = createActionButton(
                JaideUiLabels.APPLY_BUTTON, () -> TOOL_WINDOW_ACTIONS_SERVICE.applyLatestImprovement(project)
        );
        final JButton copyCodeButton = createActionButton(
                JaideUiLabels.COPY_IMPROVED_CODE_BUTTON, () -> copyLatestCode(project, controller)
        );
        final JButton backToCodeButton = createActionButton(
                JaideUiLabels.BACK_TO_CODE_BUTTON, () -> TOOL_WINDOW_ACTIONS_SERVICE.backToCode(project)
        );

        controller.bindActionControls(
                actionsPanel, explainModeSelectorPanel, showDiffButton, applyButton, copyCodeButton, backToCodeButton
        );

        actionsPanel.add(showDiffButton);
        actionsPanel.add(applyButton);
        actionsPanel.add(copyCodeButton);
        actionsPanel.add(backToCodeButton);
        return actionsPanel;
    }

    private static void copyLatestCode(Project project, JaideToolWindowController controller) {
        if (controller.isShowingTestGeneration()) {
            COPY_GENERATED_TEST_CODE_SERVICE.copyLatestGeneratedTestCode(project);
            return;
        }

        COPY_IMPROVED_CODE_SERVICE.copyLatestImprovedCode(project);
    }

    private static JButton createActionButton(String label, Runnable action) {
        final JButton button = JaideActionButtonFactory.create(label);
        button.addActionListener(event -> action.run());
        return button;
    }
}
