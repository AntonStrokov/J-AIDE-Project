package com.antonstrokov.jaide.plugin.ui.layout;

import org.intellij.lang.annotations.MagicConstant;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

public final class JaideWrapLayout extends FlowLayout {

    private static final int OUTER_GAP_COUNT = 2;

    public JaideWrapLayout(
            @MagicConstant(intValues = {
                    FlowLayout.LEFT,
                    FlowLayout.CENTER,
                    FlowLayout.RIGHT,
                    FlowLayout.LEADING,
                    FlowLayout.TRAILING
            })
            int alignment,
            int horizontalGap,
            int verticalGap
    ) {
        super(alignment, horizontalGap, verticalGap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return calculateLayoutSize(target, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        return calculateLayoutSize(target, false);
    }

    private Dimension calculateLayoutSize(Container target, boolean usePreferredSize) {
        synchronized (target.getTreeLock()) {
            final Insets insets = target.getInsets();
            final int targetWidth = resolveTargetWidth(target);
            final int horizontalInsets = insets.left + insets.right + getHgap() * OUTER_GAP_COUNT;
            final int availableRowWidth = targetWidth - horizontalInsets;

            final Dimension layoutSize = calculateRows(target, usePreferredSize, availableRowWidth);
            layoutSize.width += horizontalInsets;
            layoutSize.height += insets.top + insets.bottom + getVgap() * OUTER_GAP_COUNT;
            return layoutSize;
        }
    }

    private static int resolveTargetWidth(Container target) {
        int targetWidth = target.getWidth();
        if (targetWidth <= 0 && target.getParent() != null) {
            targetWidth = target.getParent().getWidth();
        }
        return targetWidth > 0 ? targetWidth : Integer.MAX_VALUE;
    }

    private Dimension calculateRows(Container target, boolean usePreferredSize, int availableRowWidth) {
        final Dimension layoutSize = new Dimension();
        final Dimension row = new Dimension();

        for (final Component component : target.getComponents()) {
            if (!component.isVisible()) {
                continue;
            }

            final Dimension componentSize = usePreferredSize ?
                    component.getPreferredSize() :
                    component.getMinimumSize();

            if (requiresNewRow(row, componentSize, availableRowWidth)) {
                addRow(layoutSize, row.width, row.height);
                row.setSize(0, 0);
            }

            appendComponent(row, componentSize);
        }

        if (row.width > 0) {
            addRow(layoutSize, row.width, row.height);
        }
        return layoutSize;
    }

    private boolean requiresNewRow(Dimension row, Dimension componentSize, int availableRowWidth) {
        return row.width > 0 && row.width + getHgap() + componentSize.width > availableRowWidth;
    }

    private void appendComponent(Dimension row, Dimension componentSize) {
        if (row.width > 0) {
            row.width += getHgap();
        }
        row.width += componentSize.width;
        row.height = Math.max(row.height, componentSize.height);
    }

    private void addRow(Dimension layoutSize, int rowWidth, int rowHeight) {
        layoutSize.width = Math.max(layoutSize.width, rowWidth);

        if (layoutSize.height > 0) {
            layoutSize.height += getVgap();
        }
        layoutSize.height += rowHeight;
    }
}
