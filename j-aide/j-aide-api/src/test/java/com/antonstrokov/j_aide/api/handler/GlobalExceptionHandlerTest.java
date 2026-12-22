package com.antonstrokov.j_aide.api.handler;

import com.antonstrokov.j_aide.api.dto.common.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {
    @Test
    void shouldReturnGenericMessageForUnexpectedException() {
        final GlobalExceptionHandler handler = new GlobalExceptionHandler();
        final ResponseEntity<ErrorResponse> response = handler.handleException(
                new IllegalStateException("Test exception")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        final ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("An unexpected error occurred. Please try again.", body.getError());
    }
}
