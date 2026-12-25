package com.antonstrokov.jaide.plugin.ui.tests;

import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.antonstrokov.jaide.plugin.config.JaidePreviewLayout;
import com.antonstrokov.jaide.plugin.config.JaideUiColors;
import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.antonstrokov.jaide.plugin.dto.tests.JaideTestGenerationResult;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorFontType;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.fileTypes.FileTypeManager;
import com.intellij.openapi.project.Project;
import com.intellij.ui.EditorTextField;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

public class JaideTestGenerationPreviewPanel extends JPanel {

    private static final String SCENARIO_ITEM_PREFIX = "• ";
    private final Project project;
    private final JPanel contentPanel;

    public JaideTestGenerationPreviewPanel(Project project) {
        super(new BorderLayout());

        this.project = project;

        contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(JBColor.PanelBackground);
        contentPanel.setBorder(JBUI.Borders.empty(JaidePreviewLayout.CONTENT_PADDING));

        add(new JBScrollPane(contentPanel), BorderLayout.CENTER);
    }

    public void updateTestGeneration(JaideTestGenerationResult result) {
        contentPanel.removeAll();

        addTitle();
        addTextSection(JaideUiLabels.STATUS_SECTION, JaideUiLabels.TEST_GENERATION_PREVIEW_STATUS);
        addTextSection(JaideUiLabels.SUMMARY_SECTION, result.summary());
        addTextSection(JaideUiLabels.TEST_FRAMEWORK_SECTION, result.testFramework());
        addCodeSection(result.testCode());
        addTextSection(JaideUiLabels.COVERED_SCENARIOS_SECTION, normalizeList(result.coveredScenarios()));
        addTextSection(JaideUiLabels.RISK_HINT_SECTION, result.riskHint());
        addTextSection(JaideUiLabels.CONFIDENCE_SECTION, result.confidence());

        revalidate();
        repaint();
    }

    private void addTitle() {
        final JBLabel label = new JBLabel(JaideUiLabels.TEST_GENERATION_PREVIEW_TITLE.toUpperCase());
        label.setFont(label.getFont().deriveFont(
                Font.BOLD,
                label.getFont().getSize() + JaidePreviewLayout.TITLE_FONT_SIZE_DELTA));
        label.setForeground(JaideUiColors.PREVIEW_TITLE_FOREGROUND);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(JBUI.Borders.empty(
                JaidePreviewLayout.TITLE_BORDER_TOP,
                JaidePreviewLayout.TITLE_BORDER_LEFT,
                JaidePreviewLayout.TITLE_BORDER_BOTTOM,
                JaidePreviewLayout.TITLE_BORDER_RIGHT
        ));

        contentPanel.add(label);
    }

    private JBLabel createSectionTitleLabel(String title) {
        final JBLabel titleLabel = new JBLabel(title.toUpperCase());
        titleLabel.setFont(titleLabel.getFont().deriveFont(
                Font.BOLD,
                titleLabel.getFont().getSize() + JaidePreviewLayout.SECTION_TITLE_FONT_SIZE_DELTA));
        titleLabel.setForeground(JaideUiColors.PREVIEW_SECTION_TITLE_FOREGROUND);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        titleLabel.setBorder(JBUI.Borders.empty(
                JaidePreviewLayout.SECTION_TITLE_BORDER_TOP,
                JaidePreviewLayout.SECTION_TITLE_BORDER_LEFT,
                JaidePreviewLayout.SECTION_TITLE_BORDER_BOTTOM,
                JaidePreviewLayout.SECTION_TITLE_BORDER_RIGHT
        ));

        return titleLabel;
    }

    private void addTextSection(String title, String value) {
        if (value == null || value.isBlank() ||
                JaideUiLabels.NOT_PROVIDED.equalsIgnoreCase(value.trim())) {
            return;
        }

        final JBLabel titleLabel = createSectionTitleLabel(title);

        final JTextArea valueArea = createTextArea(value);
        valueArea.setBorder(JBUI.Borders.emptyTop(JaidePreviewLayout.SECTION_VALUE_TOP_PADDING));

        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(JaidePreviewLayout.SECTION_VERTICAL_GAP));
        contentPanel.add(valueArea);
    }

    private JTextArea createTextArea(String text) {
        final JTextArea textArea = new JTextArea(text);
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(
                EditorColorsManager.getInstance()
                        .getGlobalScheme()
                        .getFont(EditorFontType.PLAIN)
        );
        textArea.setBackground(JBColor.PanelBackground);
        textArea.setForeground(JBColor.foreground());
        textArea.setBorder(JBUI.Borders.empty());
        textArea.setTabSize(JaidePreviewLayout.TEXT_AREA_TAB_SIZE);
        textArea.setAlignmentX(LEFT_ALIGNMENT);

        return textArea;
    }

    private void addCodeSection(String code) {
        if (code == null || code.isBlank()) {
            return;
        }

        final JBLabel titleLabel = createSectionTitleLabel(JaideUiLabels.GENERATED_TEST_CODE_SECTION);
        final EditorTextField codeField = createCodeField(code);

        final JBScrollPane codeScrollPane = new JBScrollPane(codeField);
        codeScrollPane.setAlignmentX(LEFT_ALIGNMENT);
        codeScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        codeScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        codeScrollPane.setPreferredSize(new Dimension(
                JaidePreviewLayout.CODE_SCROLL_PREFERRED_WIDTH,
                calculateCodeBlockViewportHeight(code)
        ));
        codeScrollPane.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                calculateCodeBlockViewportHeight(code)
        ));
        codeScrollPane.setBorder(JBUI.Borders.compound(
                JBUI.Borders.customLine(JBColor.border(), JaidePreviewLayout.CODE_BLOCK_BORDER_WIDTH),
                JBUI.Borders.empty(JaidePreviewLayout.CODE_BLOCK_PADDING)
        ));

        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(JaidePreviewLayout.SECTION_VERTICAL_GAP));
        contentPanel.add(codeScrollPane);
    }

    private EditorTextField createCodeField(String code) {
        final FileType javaFileType = FileTypeManager.getInstance().getFileTypeByExtension("java");

        final EditorTextField codeField = new EditorTextField(
                EditorFactory.getInstance().createDocument(code),
                project,
                javaFileType,
                true,
                false
        );

        codeField.setOneLineMode(false);
        codeField.setViewer(true);
        codeField.setFontInheritedFromLAF(false);
        codeField.setAlignmentX(LEFT_ALIGNMENT);
        codeField.setPreferredSize(new Dimension(
                calculateCodeContentWidth(code),
                calculateCodeContentHeight(code)
        ));

        return codeField;
    }

    private int calculateCodeBlockViewportHeight(String code) {
        return Math.clamp(
                calculateCodeContentHeight(code),
                JaidePreviewLayout.CODE_BLOCK_MIN_HEIGHT,
                JaidePreviewLayout.CODE_BLOCK_MAX_HEIGHT
        );
    }

    private int calculateCodeContentWidth(String code) {
        final int maxLineLength = getMaxLineLength(code);
        final int editorFontSize = EditorColorsManager.getInstance()
                .getGlobalScheme()
                .getEditorFontSize();

        return Math.clamp(
                (long) maxLineLength * editorFontSize,
                JaidePreviewLayout.CODE_CONTENT_MIN_WIDTH,
                JaidePreviewLayout.CODE_CONTENT_MAX_WIDTH
        );
    }

    private int calculateCodeContentHeight(String code) {
        final int lineCount = code == null || code.isBlank() ?
                JaidePreviewLayout.DEFAULT_LINE_COUNT :
                code.split(JaideConstants.LINE_BREAK_REGEX, JaideConstants.SPLIT_KEEP_TRAILING_EMPTY).length;

        final int lineHeight = EditorColorsManager.getInstance()
                .getGlobalScheme()
                .getEditorFontSize() + JaidePreviewLayout.CODE_LINE_HEIGHT_PADDING;

        return lineCount * lineHeight + JaidePreviewLayout.CODE_CONTENT_HEIGHT_PADDING;
    }

    private int getMaxLineLength(String code) {
        if (code == null || code.isBlank()) {
            return JaidePreviewLayout.DEFAULT_MAX_LINE_LENGTH;
        }

        int maxLineLength = JaidePreviewLayout.DEFAULT_MAX_LINE_LENGTH;

        for (String line : code.split(JaideConstants.LINE_BREAK_REGEX, JaideConstants.SPLIT_KEEP_TRAILING_EMPTY)) {
            maxLineLength = Math.max(maxLineLength, line.length());
        }

        return maxLineLength;
    }

    private String normalizeList(List<String> values) {
        if (values == null || values.isEmpty()) {
            return JaideUiLabels.NOT_PROVIDED_BY_MODEL;
        }

        final StringBuilder builder = new StringBuilder();

        for (String value : values) {
            if (value != null && !value.isBlank()) {
                builder.append(SCENARIO_ITEM_PREFIX)
                        .append(value)
                        .append(System.lineSeparator());
            }
        }

        if (builder.isEmpty()) {
            return JaideUiLabels.NOT_PROVIDED_BY_MODEL;
        }

        return builder.toString();
    }
}
