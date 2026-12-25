package com.antonstrokov.j_aide.api.handler;

import com.antonstrokov.j_aide.api.dto.common.ErrorResponse;
import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.exception.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import static com.antonstrokov.j_aide.api.util.Constants.INVALID_REQUEST_BODY_MESSAGE;
import static com.antonstrokov.j_aide.api.util.Constants.INVALID_REQUEST_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.OLLAMA_SERVER_ERROR_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.OLLAMA_SERVER_ERROR_MESSAGE;
import static com.antonstrokov.j_aide.api.util.Constants.OLLAMA_TIMEOUT_LOG;
import static com.antonstrokov.j_aide.api.util.Constants.OLLAMA_TIMEOUT_MESSAGE;
import static com.antonstrokov.j_aide.api.util.Constants.UNEXPECTED_ERROR_MESSAGE;
import static com.antonstrokov.j_aide.api.util.Constants.UNHANDLED_EXCEPTION_LOG;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException ex) {
        LOG.warn(INVALID_REQUEST_LOG, ex.getMessage());
        return ResponseEntity.badRequest().body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableRequestBody() {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(INVALID_REQUEST_BODY_MESSAGE));
    }

    @ExceptionHandler(InternalServerException.class)
    public ResponseEntity<ErrorResponse> handleOllamaServerError(InternalServerException ex) {
        LOG.warn(OLLAMA_SERVER_ERROR_LOG, ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ErrorResponse(OLLAMA_SERVER_ERROR_MESSAGE));
    }

    @ExceptionHandler(TimeoutException.class)
    public ResponseEntity<ErrorResponse> handleOllamaTimeout(TimeoutException ex) {
        LOG.warn(OLLAMA_TIMEOUT_LOG, ex);
        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                .body(new ErrorResponse(OLLAMA_TIMEOUT_MESSAGE));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception ex) {
        LOG.error(UNHANDLED_EXCEPTION_LOG, ex);

        return ResponseEntity
                .internalServerError()
                .body(new ErrorResponse(UNEXPECTED_ERROR_MESSAGE));
    }
}
