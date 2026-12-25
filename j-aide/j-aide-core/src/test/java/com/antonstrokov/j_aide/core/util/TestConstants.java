package com.antonstrokov.j_aide.core.util;

public final class TestConstants {
    public static final String JAVA_LANGUAGE = "java";
    public static final String KOTLIN_LANGUAGE = "kotlin";
    public static final String FAST_MODE = "FAST";

    public static final String PROJECT_NAME = "demo-project";
    public static final String MODULE_NAME = "demo-module";
    public static final String JAVA_FILE_NAME = "Example.java";
    public static final String KOTLIN_FILE_NAME = "Example.kt";

    public static final String EXAMPLE_CODE = "class Example {}";
    public static final String MAIN_METHOD_CODE = "class Example { void main() {} }";
    public static final String EXPLANATION_SUMMARY = "Example explanation";

    public static final String LOOPBACK_HOST = "127.0.0.1";
    public static final String HTTP_URL_TEMPLATE = "http://%s:%s";
    public static final double OLLAMA_TEMPERATURE = 0.1;
    public static final int OLLAMA_CODE_MAX_LENGTH = 2000;
    public static final int OLLAMA_ERROR_MAX_LENGTH = 15000;
    public static final int OLLAMA_STRUCTURAL_CONTEXT_MAX_LENGTH = 2000;

    private TestConstants() {
    }
}
