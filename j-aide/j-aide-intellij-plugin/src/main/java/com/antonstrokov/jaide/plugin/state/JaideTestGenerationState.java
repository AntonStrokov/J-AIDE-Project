package com.antonstrokov.jaide.plugin.state;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.project.Project;

@Service(Service.Level.PROJECT)
public final class JaideTestGenerationState implements Disposable {
    private volatile JaideLastGeneratedTest latestGeneratedTest;

    public static JaideTestGenerationState getInstance(Project project) {
        return project.getService(JaideTestGenerationState.class);
    }

    public JaideLastGeneratedTest getLatestGeneratedTest() {
        return latestGeneratedTest;
    }

    public void setLatestGeneratedTest(JaideLastGeneratedTest generatedTest) {
        latestGeneratedTest = generatedTest;
    }

    public void clear() {
        latestGeneratedTest = null;
    }

    @Override
    public void dispose() {
        clear();
    }
}
