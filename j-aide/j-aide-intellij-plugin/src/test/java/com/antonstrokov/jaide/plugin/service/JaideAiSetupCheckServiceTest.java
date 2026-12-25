package com.antonstrokov.jaide.plugin.service;

import com.antonstrokov.jaide.plugin.dto.health.JaideHealthResponse;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.antonstrokov.jaide.plugin.util.TestConstants.CONNECTION_REFUSED_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaideAiSetupCheckServiceTest {

    private final JaideAiSetupCheckService service =
            new JaideAiSetupCheckService();

    @Test
    void shouldNotReportResultConsumerFailureAsBackendFailure() {
        final JaideHealthResponse response = new JaideHealthResponse(
                null, null, null,
                null, 0L, "Test response",
                null, null
        );
        final IllegalStateException uiFailure =
                new IllegalStateException("Preview update failed");
        final AtomicInteger backendErrorCount = new AtomicInteger();

        final IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> service.runCheck(
                        () -> response,
                        ignored -> {
                            throw uiFailure;
                        },
                        ignored -> backendErrorCount.incrementAndGet()
                )
        );

        assertSame(uiFailure, thrown);
        assertEquals(0, backendErrorCount.get());
    }

    @Test
    void shouldReportBackendFailureWithoutUpdatingResult() {
        final AtomicInteger resultCount = new AtomicInteger();
        final List<String> errorMessages = new ArrayList<>();

        service.runCheck(
                () -> {
                    throw new IOException(CONNECTION_REFUSED_MESSAGE);
                },
                ignored -> resultCount.incrementAndGet(),
                errorMessages::add
        );

        assertEquals(0, resultCount.get());
        assertEquals(1, errorMessages.size());
        assertTrue(errorMessages.getFirst().contains("backend is not available"));
    }

    @Test
    void shouldReportBackendTimeoutWithoutUpdatingResult() {
        final AtomicInteger resultCount = new AtomicInteger();
        final List<String> errorMessages = new ArrayList<>();

        service.runCheck(
                () -> {
                    throw new HttpTimeoutException("request timed out");
                },
                ignored -> resultCount.incrementAndGet(),
                errorMessages::add
        );

        assertEquals(0, resultCount.get());
        assertEquals(
                List.of("J-Aide backend did not respond in time. Please try again."),
                errorMessages
        );
    }
}
