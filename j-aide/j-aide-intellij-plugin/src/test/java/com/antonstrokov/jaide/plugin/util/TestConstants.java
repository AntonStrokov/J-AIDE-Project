package com.antonstrokov.jaide.plugin.util;

public final class TestConstants {

    public static final String JAVA_LANGUAGE = "java";
    public static final String KOTLIN_LANGUAGE = "kotlin";
    public static final String TEMP_DIRECTORY_PROPERTY = "java.io.tmpdir";
    public static final String PROJECT_NAME = "demo-project";
    public static final String MODULE_NAME = "demo-module";
    public static final String IDE_VERSION_2025_1 = "2025.1";
    public static final String IDE_VERSION_2026_2 = "2026.2";

    public static final String JAVA_FILE_NAME = "Example.java";
    public static final String KOTLIN_FILE_NAME = "Example.kt";
    public static final String CALCULATOR_JAVA_FILE_NAME = "Calculator.java";
    public static final String CALCULATOR_KOTLIN_FILE_NAME = "Calculator.kt";
    public static final String CALCULATOR_CLASS_DECLARATION = "public class Calculator";
    public static final String JAVA_ADD_METHOD_SIGNATURE = "int add(int a, int b)";
    public static final String KOTLIN_ADD_FUNCTION = "fun add(a: Int, b: Int): Int = a + b";

    public static final String ORIGINAL_METHOD_NAME = "main";
    public static final String IMPROVED_METHOD_NAME = "executeProgram";
    public static final String METHOD_SYMBOL_KIND = "method";
    public static final String RENAME_OPERATION = "rename";

    public static final String MODEL_NOT_FOUND_CODE = "MODEL_NOT_FOUND";
    public static final String FUTURE_DIAGNOSTIC_CODE = "FUTURE_DIAGNOSTIC_CODE";
    public static final String TRACE_ID = "test-trace-id";
    public static final String CONNECTION_REFUSED_MESSAGE = "Connection refused";

    public static final int EDITOR_SELECTION_START_LINE = 10;
    public static final int EDITOR_SELECTION_END_LINE = 12;

    private TestConstants() {
    }
}
