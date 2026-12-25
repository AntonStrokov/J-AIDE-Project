package com.antonstrokov.jaide.plugin.ui.layout;

import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.FlowLayout;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JaideWrapLayoutTest {

    private static final int HORIZONTAL_GAP = 8;
    private static final int VERTICAL_GAP = 6;
    private static final int NARROW_WIDTH = 130;
    private static final Dimension FIRST_PREFERRED_SIZE = new Dimension(50, 20);
    private static final Dimension SECOND_PREFERRED_SIZE = new Dimension(50, 25);
    private static final Dimension THIRD_PREFERRED_SIZE = new Dimension(50, 30);
    private static final Dimension COMPONENT_MINIMUM_SIZE = new Dimension(20, 10);
    private static final Dimension WRAPPED_SIZE = new Dimension(124, 73);
    private static final Dimension UNWRAPPED_SIZE = new Dimension(182, 42);
    private static final Dimension VISIBLE_MINIMUM_SIZE = new Dimension(64, 22);

    @Test
    void shouldWrapComponentsWhenWidthIsLimited() {
        final JPanel panel = createPanel();
        panel.setSize(NARROW_WIDTH, 0);

        final Dimension size = panel.getPreferredSize();

        assertEquals(WRAPPED_SIZE, size);
    }

    @Test
    void shouldUseParentWidthWhenPanelWidthIsUnknown() {
        final JPanel parent = new JPanel();
        parent.setSize(NARROW_WIDTH, 0);
        final JPanel panel = createPanel();
        parent.add(panel);

        final Dimension size = panel.getPreferredSize();

        assertEquals(WRAPPED_SIZE, size);
    }

    @Test
    void shouldKeepSingleRowWhenWidthIsUnknown() {
        final JPanel panel = createPanel();

        final Dimension size = panel.getPreferredSize();

        assertEquals(UNWRAPPED_SIZE, size);
    }

    @Test
    void shouldIgnoreHiddenComponentsWhenCalculatingMinimumSize() {
        final JPanel panel = createPanel();
        panel.getComponent(panel.getComponentCount() - 1).setVisible(false);

        final Dimension size = panel.getMinimumSize();

        assertEquals(VISIBLE_MINIMUM_SIZE, size);
    }

    private static JPanel createPanel() {
        final JPanel panel = new JPanel(new JaideWrapLayout(FlowLayout.LEFT, HORIZONTAL_GAP, VERTICAL_GAP));
        panel.add(createComponent(FIRST_PREFERRED_SIZE));
        panel.add(createComponent(SECOND_PREFERRED_SIZE));
        panel.add(createComponent(THIRD_PREFERRED_SIZE));
        return panel;
    }

    private static JPanel createComponent(Dimension preferredSize) {
        final JPanel component = new JPanel();
        component.setPreferredSize(preferredSize);
        component.setMinimumSize(COMPONENT_MINIMUM_SIZE);
        return component;
    }
}
