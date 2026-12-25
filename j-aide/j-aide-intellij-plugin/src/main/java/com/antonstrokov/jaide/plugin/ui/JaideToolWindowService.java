package com.antonstrokov.jaide.plugin.ui;

import com.antonstrokov.jaide.plugin.config.JaideConstants;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;

public class JaideToolWindowService {

    public void open(Project project) {
        if (project == null) {
            return;
        }

        ApplicationManager.getApplication().invokeLater(() -> {
            final ToolWindow toolWindow = ToolWindowManager
                    .getInstance(project)
                    .getToolWindow(JaideConstants.TOOL_WINDOW_ID);

            if (toolWindow != null) {
                toolWindow.activate(null);
            }
        });
    }

    public void hide(Project project) {
        if (project == null) {
            return;
        }

        ApplicationManager.getApplication().invokeLater(() -> {
            final ToolWindow toolWindow = ToolWindowManager
                    .getInstance(project)
                    .getToolWindow(JaideConstants.TOOL_WINDOW_ID);

            if (toolWindow != null) {
                toolWindow.hide(null);
            }
        });
    }
}
