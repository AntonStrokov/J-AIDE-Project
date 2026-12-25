package com.antonstrokov.jaide.plugin.config;

public final class JaideConstants {

    public static final String BACKEND_BASE_URL = "http://localhost:8080";

    public static final String EXPLAIN_URL = BACKEND_BASE_URL + "/ai/explain";
    public static final String IMPROVE_URL = BACKEND_BASE_URL + "/ai/improve";
    public static final String EXPLAIN_ERROR_URL = BACKEND_BASE_URL + "/ai/explain-error";
    public static final String TESTS_URL = BACKEND_BASE_URL + "/ai/tests";
    public static final String AI_HEALTH_URL = BACKEND_BASE_URL + "/ai/health";

    public static final String TOOL_WINDOW_ID = "J-Aide";
    public static final String NOTIFICATION_GROUP = "J-Aide Notifications";

    public static final String EXPLAIN_TASK_TITLE = "J-Aide: Explaining selected code";
    public static final String IMPROVE_TASK_TITLE = "J-Aide: Improving selected code";
    public static final String EXPLAIN_ERROR_TASK_TITLE = "J-Aide: Explaining runtime error";
    public static final String GENERATE_TESTS_TASK_TITLE = "J-Aide: Generating tests";
    public static final String CHECK_AI_SETUP_TASK_TITLE = "J-Aide: Checking AI setup";

    public static final int MAX_RUNTIME_ERROR_VALIDATION_TEXT_LENGTH = 32768;

    public static final String JAVA_LANGUAGE = "java";
    public static final String KOTLIN_LANGUAGE = "kotlin";
    public static final String SQL_LANGUAGE = "sql";
    public static final String XML_LANGUAGE = "xml";
    public static final String JAVASCRIPT_LANGUAGE = "javascript";
    public static final String PLAIN_TEXT_LANGUAGE = "plain_text";
    public static final String KOTLIN_EXTENSION = "kt";
    public static final String JAVASCRIPT_EXTENSION = "js";

    public static final String CONTENT_TYPE_HEADER = "Content-Type";
    public static final String APPLICATION_JSON = "application/json";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String BACKEND_HTTP_STATUS_MESSAGE = "Backend request failed with HTTP status %s";
    public static final String BACKEND_HTTP_BODY_MESSAGE = "Backend request failed with HTTP status %s: %s";
    public static final String BACKEND_TIMEOUT_MESSAGE = "Backend response exceeded %s";
    public static final String BACKEND_REQUEST_FAILED_MESSAGE = "Backend request failed";

    public static final String HTTP_REQUEST_LOG = "Sending HTTP request to %s";
    public static final String HTTP_RESPONSE_LOG =
            "Backend returned %s response, statusCode=%s, responseTimeMs=%s, responseBodyLength=%s";
    public static final String HTTP_ERROR_RESPONSE = "error";
    public static final String HTTP_SUCCESS_RESPONSE = "successful";

    public static final String LINE_FEED = "\n";
    public static final String CARRIAGE_RETURN = "\r";
    public static final String CRLF = "\r\n";
    public static final String LINE_BREAK_REGEX = "\\R";
    public static final int SPLIT_KEEP_TRAILING_EMPTY = -1;

    private JaideConstants() {
    }
}
