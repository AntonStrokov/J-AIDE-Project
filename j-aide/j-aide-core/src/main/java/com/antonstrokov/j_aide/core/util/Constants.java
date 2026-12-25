package com.antonstrokov.j_aide.core.util;

public final class Constants {

    public static final String FIELD_SUMMARY = "summary";
    public static final String FIELD_DETAILS = "details";
    public static final String FIELD_COMPLEXITY = "complexity";
    public static final String FIELD_INPUT_TYPE = "inputType";
    public static final String FIELD_IMPROVED_CODE = "improvedCode";
    public static final String FIELD_RISK_HINT = "riskHint";
    public static final String FIELD_CONFIDENCE = "confidence";
    public static final String FIELD_TEST_CODE = "testCode";
    public static final String FIELD_TEST_FRAMEWORK = "testFramework";
    public static final String FIELD_LIKELY_CAUSE = "likelyCause";
    public static final String FIELD_WHERE_TO_LOOK = "whereToLook";
    public static final String FIELD_CODE = "code";
    public static final String FIELD_ERROR_TEXT = "errorText";
    public static final String FIELD_STRUCTURAL_CONTEXT = "structuralContext";
    public static final String FIELD_LANGUAGE = "language";
    public static final String FIELD_FILE_NAME = "fileName";
    public static final String FIELD_LINE_START = "lineStart";
    public static final String FIELD_LINE_END = "lineEnd";
    public static final String FIELD_PROJECT_NAME = "projectName";
    public static final String FIELD_MODULE_NAME = "moduleName";
    public static final String FIELD_PLUGIN_VERSION = "pluginVersion";
    public static final String FIELD_IDE_VERSION = "ideVersion";
    public static final String FIELD_CHANGES = "changes";
    public static final String FIELD_COVERED_SCENARIOS = "coveredScenarios";
    public static final String FIELD_SUGGESTED_FIXES = "suggestedFixes";

    public static final String FAST_MODE = "FAST";
    public static final String SMART_MODE = "SMART";
    public static final String DEEP_MODE = "DEEP";
    public static final String JAVA_LANGUAGE = "java";
    public static final String UNKNOWN_VALUE = "unknown";
    public static final String LOW_CONFIDENCE = "low";
    public static final String NOT_PROVIDED = "not provided";
    public static final String UNSTRUCTURED_RESPONSE_SUMMARY = "Не удалось структурировать ответ AI";
    public static final String RAW_RESPONSE_HINT = "Проверь сырой ответ модели в rawJson";
    public static final String MISSING_AI_FIELD_MESSAGE = "Invalid AI JSON structure: %s is missing";
    public static final String BLANK_FIELD_MESSAGE = "%s must not be blank";

    public static final String RETRY_PROMPT_TEMPLATE = """
        %s

        Твой предыдущий ответ был невалидным.
        Исправь его и верни только корректный JSON строго по указанной структуре.
        Без markdown, без ``` и без пояснений.""";
    public static final String DEFAULT_RISK_HINT = "Явных рисков не обнаружено";
    public static final String IMPROVE_FALLBACK_RISK =
            "Улучшенный код не был применён, потому что ответ AI не удалось распарсить";
    public static final String TEST_FALLBACK_RISK =
            "Тестовый код не был сгенерирован надёжно, потому что ответ AI не удалось распарсить";
    public static final String ERROR_FALLBACK_CAUSE = "Ответ AI не удалось распарсить в ожидаемую JSON-структуру";
    public static final String ERROR_FALLBACK_FIX = "Повтори запрос или уточни текст ошибки";
    public static final String ERROR_FALLBACK_RISK =
            "Ошибка не была проанализирована надёжно, потому что ответ AI не удалось структурировать";

    public static final String JSON_MARKDOWN_FENCE = "```json";
    public static final String MARKDOWN_FENCE = "```";
    public static final String JSON_SUMMARY_START = "{\"summary\"";
    public static final char JSON_CLOSING_BRACE = '}';

    public static final int MIN_LINE_NUMBER = 1;
    public static final String MIN_LINE_NUMBER_MESSAGE = "%s must be >= %s";
    public static final String MAX_CODE_LENGTH_LOG = "Configured maxCodeLength={}";
    public static final String MAX_ERROR_LENGTH_LOG = "Configured maxErrorTextLength={}";
    public static final String MAX_STRUCTURAL_CONTEXT_LENGTH_LOG = "Configured maxStructuralContextLength={}";

    public static final String EXPLAIN_OPERATION = "explain";
    public static final String IMPROVE_OPERATION = "improve";
    public static final String TEST_GENERATION_OPERATION = "test generation";
    public static final String ERROR_EXPLANATION_OPERATION = "error explanation";
    public static final String RETRY_DISABLED_LOG = "AI {} response parsing failed, returning fallback without retry";
    public static final String RETRY_FIRST_FAILURE_LOG = "First AI {} response parsing failed, retrying once";
    public static final String RETRY_SUCCESS_LOG = "Retry succeeded and returned valid structured {} response";
    public static final String RETRY_FAILURE_LOG = "AI {} retry also failed, returning fallback";

    public static final String MODEL_TRIAL_PROMPT = "Reply with OK.";
    public static final String INVALID_MODEL_LIST_MESSAGE = "AI provider returned an invalid model list.";
    public static final String MODEL_NOT_AVAILABLE_MESSAGE = "Configured AI model is not available: %s";
    public static final String MODEL_TRIAL_FAILED_MESSAGE = "Configured AI model did not pass trial generation: %s";
    public static final String MODEL_READY_MESSAGE = "AI provider and configured model are ready.";
    public static final String MODEL_AVAILABLE_MESSAGE = "AI provider and configured model are available.";
    public static final String PROVIDER_HTTP_ERROR_MESSAGE = "AI provider returned HTTP %s: %s";
    public static final String PROVIDER_UNREACHABLE_MESSAGE = "AI provider is not reachable: %s";
    public static final String PROVIDER_HTTP_ERROR_LOG =
            "Ollama provider health check failed: baseUrl={}, httpStatus={}";
    public static final String PROVIDER_UNREACHABLE_LOG = "Ollama provider health check failed: baseUrl={}";

    private Constants() {
    }
}
