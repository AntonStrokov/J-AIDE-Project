package com.antonstrokov.j_aide.api.util;

public final class Constants {

    public static final String EXPLAIN_ENDPOINT = "/ai/explain";
    public static final String IMPROVE_ENDPOINT = "/ai/improve";
    public static final String TEST_GENERATION_ENDPOINT = "/ai/tests";
    public static final String ERROR_EXPLAIN_ENDPOINT = "/ai/explain-error";
    public static final String PING_ENDPOINT = "/ping";
    public static final String EXPLAIN_STATUS_ENDPOINT = "/explain";
    public static final String BACKEND_INFO_ENDPOINT = "/backend-info";
    public static final String AI_HEALTH_ENDPOINT = "/ai/health";
    public static final String DIAGNOSTICS_PARAM = "diagnostics";
    public static final String DEFAULT_DIAGNOSTICS = "false";

    public static final String BACKEND_STATUS_UP = "UP";
    public static final String OLLAMA_PROVIDER = "OLLAMA";
    public static final String TRACE_ID_KEY = "traceId";
    public static final String PLAIN_TEXT_LANGUAGE = "plain_text";
    public static final String LINE_RANGE_TEMPLATE = "%s-%s";

    public static final String EMPTY_CODE_MESSAGE = "Code is empty";
    public static final String EMPTY_ERROR_MESSAGE = "Error text is empty";
    public static final String INVALID_REQUEST_BODY_MESSAGE = "Invalid or missing request body";
    public static final String OLLAMA_SERVER_ERROR_MESSAGE = "Ollama returned a server error. Please try again.";
    public static final String OLLAMA_TIMEOUT_MESSAGE = "Ollama did not respond in time. Please try again.";
    public static final String UNEXPECTED_ERROR_MESSAGE = "An unexpected error occurred. Please try again.";

    public static final String EXPLAIN_CONTEXT_OPERATION = "Explain";
    public static final String IMPROVE_CONTEXT_OPERATION = "Improve";
    public static final String TEST_GENERATION_CONTEXT_OPERATION = "Test generation";
    public static final String ERROR_EXPLAIN_CONTEXT_OPERATION = "Error explanation";
    public static final String REQUEST_CONTEXT_LOG =
            "%s context: language={}, mode={}, fileName={}, lineStart={}, lineEnd={}, %s";
    public static final String REQUEST_METADATA_LOG = "projectName={}, moduleName={}, pluginVersion={}, ideVersion={}";

    public static final String RECEIVED_EXPLAIN_LOG = "Received explain request, code length={}";
    public static final String RECEIVED_IMPROVE_LOG = "Received improve request, code length={}";
    public static final String RECEIVED_TEST_GENERATION_LOG = "Received test generation request, code length={}";
    public static final String RECEIVED_ERROR_EXPLAIN_LOG = "Received error explanation request, errorText length={}";
    public static final String EXPLAIN_RESULT_LOG =
            "Explain result: complexity={}, confidence={}, success={}, responseTimeMs={}";
    public static final String IMPROVE_RESULT_LOG = "Improve result: confidence={}, success={}, responseTimeMs={}";
    public static final String TEST_GENERATION_RESULT_LOG =
            "Test generation result: framework={}, confidence={}, success={}, responseTimeMs={}";
    public static final String ERROR_EXPLAIN_RESULT_LOG =
            "Error explanation result: confidence={}, success={}, responseTimeMs={}";

    public static final String INVALID_REQUEST_LOG = "Invalid request: {}";
    public static final String OLLAMA_SERVER_ERROR_LOG = "Ollama returned a server error";
    public static final String OLLAMA_TIMEOUT_LOG = "Ollama did not respond in time";
    public static final String UNHANDLED_EXCEPTION_LOG = "Unhandled exception occurred";

    private Constants() {
    }
}
