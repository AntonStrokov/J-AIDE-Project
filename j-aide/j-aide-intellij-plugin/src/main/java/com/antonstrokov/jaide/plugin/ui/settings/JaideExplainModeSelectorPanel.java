package com.antonstrokov.jaide.plugin.ui.settings;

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
        super(new FlowLayout(FlowLayout.LEFT, 8, 0));

        setBackground(JBColor.PanelBackground);
        setBorder(JBUI.Borders.emptyBottom(8));

        final JLabel label = new JLabel("Code explain mode:");
        label.setToolTipText("Controls FAST / SMART / DEEP mode for Explain Selected Code only.");

        final ComboBox<JaideExplainMode> modeComboBox = new ComboBox<>(JaideExplainMode.values());
        modeComboBox.setToolTipText("Controls FAST / SMART / DEEP mode for Explain Selected Code only.");
        modeComboBox.setSelectedItem(JaideExplainModeState.getCurrentMode());
        modeComboBox.addActionListener(event -> {
            final Object selectedItem = modeComboBox.getSelectedItem();

            if (selectedItem instanceof JaideExplainMode selectedMode) {
                JaideExplainModeState.setCurrentMode(selectedMode);
            }
        });

        add(label);
        add(modeComboBox);
    }
}
