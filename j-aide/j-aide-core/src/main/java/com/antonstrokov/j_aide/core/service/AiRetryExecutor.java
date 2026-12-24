package com.antonstrokov.j_aide.core.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;
import java.util.function.Function;

import static com.antonstrokov.j_aide.core.util.Constants.RETRY_DISABLED_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.RETRY_FAILURE_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.RETRY_FIRST_FAILURE_LOG;
import static com.antonstrokov.j_aide.core.util.Constants.RETRY_SUCCESS_LOG;

final class AiRetryExecutor {

    private static final Logger LOG = LoggerFactory.getLogger(AiRetryExecutor.class);
    private final Function<String, String> modelRequest;

    AiRetryExecutor(Function<String, String> modelRequest) {
        this.modelRequest = modelRequest;
    }

    <T> T execute(
            String response,
            String prompt,
            boolean shouldRetry,
            String operation,
            ResultParser<T> parser,
            Function<String, T> fallback,
            Consumer<T> markRetried
    ) {
        try {
            return parser.parse(response);
        } catch (Exception exception) {
            if (!shouldRetry) {
                LOG.warn(RETRY_DISABLED_LOG, operation, exception);
                return fallback.apply(response);
            }

            LOG.warn(RETRY_FIRST_FAILURE_LOG, operation, exception);
            return retry(response, prompt, operation, parser, fallback, markRetried);
        }
    }

    private <T> T retry(
            String response,
            String prompt,
            String operation,
            ResultParser<T> parser,
            Function<String, T> fallback,
            Consumer<T> markRetried
    ) {
        String retryResponse = null;

        try {
            final String retryPrompt = AiPromptBuilder.buildRetryPrompt(prompt);
            retryResponse = modelRequest.apply(retryPrompt);
            final T retryResult = parser.parse(retryResponse);
            markRetried.accept(retryResult);
            LOG.info(RETRY_SUCCESS_LOG, operation);
            return retryResult;
        } catch (Exception exception) {
            LOG.warn(RETRY_FAILURE_LOG, operation, exception);
            return fallback.apply(retryResponse != null ? retryResponse : response);
        }
    }

    @FunctionalInterface
    interface ResultParser<T> {

        T parse(String response) throws JsonProcessingException;
    }
}
