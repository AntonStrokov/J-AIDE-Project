package com.antonstrokov.jaide.plugin.ui.settings;

import com.antonstrokov.jaide.plugin.config.JaidePreviewLayout;
import com.antonstrokov.jaide.plugin.config.JaideUiLabels;
import com.antonstrokov.jaide.plugin.model.JaideExplainMode;
import com.antonstrokov.jaide.plugin.state.JaideExplainModeState;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.JBColor;
import com.intellij.util.ui.JBUI;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.FlowLayout;

public class JaideExplainModeSelectorPanel extends JPanel {

    public JaideExplainModeSelectorPanel() {
        super(new FlowLayout(
                FlowLayout.LEFT,
                JaidePreviewLayout.EXPLAIN_MODE_HORIZONTAL_GAP,
                JaidePreviewLayout.EXPLAIN_MODE_VERTICAL_GAP
        ));

        setBackground(JBColor.PanelBackground);
        setBorder(JBUI.Borders.emptyBottom(JaidePreviewLayout.EXPLAIN_MODE_BOTTOM_PADDING));

        final JLabel label = new JLabel(JaideUiLabels.EXPLAIN_MODE_LABEL);
        label.setToolTipText(JaideUiLabels.EXPLAIN_MODE_TOOLTIP);

        final ComboBox<JaideExplainMode> modeComboBox = createModeComboBox();
        add(label);
        add(modeComboBox);
    }

    private static ComboBox<JaideExplainMode> createModeComboBox() {
        final ComboBox<JaideExplainMode> modeComboBox = new ComboBox<>(JaideExplainMode.values());
        modeComboBox.setToolTipText(JaideUiLabels.EXPLAIN_MODE_TOOLTIP);
        modeComboBox.setSelectedItem(JaideExplainModeState.getCurrentMode());
        modeComboBox.addActionListener(event -> {
            final Object selectedItem = modeComboBox.getSelectedItem();

            if (selectedItem instanceof JaideExplainMode selectedMode) {
                JaideExplainModeState.setCurrentMode(selectedMode);
            }
        });
        return modeComboBox;
    }
}
