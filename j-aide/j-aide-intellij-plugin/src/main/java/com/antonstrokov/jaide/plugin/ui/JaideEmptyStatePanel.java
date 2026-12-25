package com.antonstrokov.jaide.plugin.ui;

import com.antonstrokov.jaide.plugin.config.JaidePreviewLayout;
import com.antonstrokov.jaide.plugin.config.JaideUiColors;
import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

public class JaideEmptyStatePanel extends JPanel {

    private final Runnable startWithCodeAction;

    public JaideEmptyStatePanel(Runnable startWithCodeAction) {
        super(new BorderLayout());
        this.startWithCodeAction = startWithCodeAction;

        add(new JBScrollPane(createContentPanel()), BorderLayout.CENTER);
        add(createStartWithCodeButton(), BorderLayout.SOUTH);
    }

    private static JPanel createContentPanel() {
        final JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(JBColor.PanelBackground);
        contentPanel.setBorder(JBUI.Borders.empty(JaidePreviewLayout.CONTENT_PADDING));

        contentPanel.add(createTitleLabel());
        contentPanel.add(createBodyLabel(JaideUiLabels.EMPTY_STATE_INTRO));

        addSection(contentPanel, JaideUiLabels.EMPTY_STATE_CODE_ACTIONS_SECTION,
                createActionLabel(JaideUiLabels.EMPTY_STATE_EXPLAIN_ACTION),
                createActionLabel(JaideUiLabels.EMPTY_STATE_IMPROVE_ACTION),
                createActionLabel(JaideUiLabels.EMPTY_STATE_GENERATE_TESTS_ACTION));

        addSection(contentPanel, JaideUiLabels.EMPTY_STATE_ERROR_ANALYSIS_SECTION,
                createBodyLabel(JaideUiLabels.EMPTY_STATE_ERROR_HINT),
                createActionLabel(JaideUiLabels.EMPTY_STATE_EXPLAIN_ERROR_ACTION));

        addSection(contentPanel, JaideUiLabels.EMPTY_STATE_AI_SETUP_SECTION,
                createBodyLabel(JaideUiLabels.EMPTY_STATE_AI_SETUP_HINT));

        addSection(contentPanel, JaideUiLabels.EMPTY_STATE_NOTE_SECTION,
                createBodyLabel(JaideUiLabels.EMPTY_STATE_RESTART_NOTE));

        return contentPanel;
    }

    private static void addSection(JPanel contentPanel, String title, JComponent... components) {
        contentPanel.add(Box.createVerticalStrut(JaidePreviewLayout.EMPTY_STATE_SECTION_GAP));
        contentPanel.add(createSectionTitleLabel(title));

        for (final JComponent component : components) {
            contentPanel.add(component);
        }
    }

    private JComponent createStartWithCodeButton() {
        final JButton button = JaideActionButtonFactory.create(
                JaideUiLabels.START_WITH_CODE_BUTTON
        );
        button.addActionListener(event -> startWithCodeAction.run());

        final JPanel buttonPanel = new JPanel(new FlowLayout(
                FlowLayout.LEFT,
                JaidePreviewLayout.EMPTY_STATE_BUTTON_GAP,
                JaidePreviewLayout.EMPTY_STATE_BUTTON_GAP
        ));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(JBUI.Borders.empty(
                JaidePreviewLayout.EMPTY_STATE_BUTTON_VERTICAL_PADDING,
                JaidePreviewLayout.CONTENT_PADDING
        ));
        buttonPanel.setAlignmentX(LEFT_ALIGNMENT);
        buttonPanel.add(button);

        return buttonPanel;
    }

    private static JBLabel createTitleLabel() {
        final JBLabel label = new JBLabel(JaideUiLabels.EMPTY_STATE_TITLE);
        label.setFont(label.getFont().deriveFont(
                Font.BOLD, label.getFont().getSize() + JaidePreviewLayout.EMPTY_STATE_TITLE_FONT_SIZE_DELTA
        ));
        label.setForeground(JaideUiColors.PREVIEW_TITLE_FOREGROUND);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(JBUI.Borders.emptyBottom(JaidePreviewLayout.EMPTY_STATE_TITLE_BOTTOM_PADDING));
        return label;
    }

    private static JBLabel createSectionTitleLabel(String text) {
        final JBLabel label = new JBLabel(text.toUpperCase());
        label.setFont(label.getFont().deriveFont(
                Font.BOLD, label.getFont().getSize() + JaidePreviewLayout.EMPTY_STATE_SECTION_TITLE_FONT_SIZE_DELTA
        ));
        label.setForeground(JaideUiColors.PREVIEW_SECTION_TITLE_FOREGROUND);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(JBUI.Borders.emptyBottom(JaidePreviewLayout.EMPTY_STATE_SECTION_TITLE_BOTTOM_PADDING));
        return label;
    }

    private static JComponent createBodyLabel(String text) {
        final JTextArea textArea = new JTextArea(text) {
            @Override
            public Dimension getMaximumSize() {
                final Dimension preferredSize = getPreferredSize();
                return new Dimension(Integer.MAX_VALUE, preferredSize.height);
            }
        };
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setOpaque(false);
        textArea.setForeground(JBColor.foreground());
        textArea.setFont(UIManager.getFont(JaidePreviewLayout.LABEL_FONT_KEY));
        textArea.setAlignmentX(LEFT_ALIGNMENT);
        textArea.setBorder(JBUI.Borders.emptyBottom(JaidePreviewLayout.EMPTY_STATE_BODY_BOTTOM_PADDING));
        return textArea;
    }

    private static JBLabel createActionLabel(String text) {
        final JBLabel label = new JBLabel(JaideUiLabels.ACTION_LABEL_TEMPLATE.formatted(text));
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setForeground(JaideUiColors.PREVIEW_SECTION_TITLE_FOREGROUND);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(JBUI.Borders.emptyBottom(JaidePreviewLayout.EMPTY_STATE_ACTION_BOTTOM_PADDING));
        return label;
    }
}
