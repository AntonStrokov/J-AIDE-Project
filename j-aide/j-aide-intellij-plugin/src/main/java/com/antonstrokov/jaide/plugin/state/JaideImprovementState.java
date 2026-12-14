package com.antonstrokov.jaide.plugin.state;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.project.Project;

@Service(Service.Level.PROJECT)
public final class JaideImprovementState implements Disposable {
    private volatile JaideLastImprovement latestImprovement;

    public static JaideImprovementState getInstance(Project project) {
        return project.getService(JaideImprovementState.class);
    }

    public JaideLastImprovement getLatestImprovement() {
        return latestImprovement;
    }

    public void setLatestImprovement(JaideLastImprovement improvement) {
        latestImprovement = improvement;
    }

    public void clear() {
        latestImprovement = null;
    }

    @Override
    public void dispose() {
        clear();
    }
}
