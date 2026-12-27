package com.vishwambhar.claude.service;

import com.anthropic.client.AnthropicClient;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketServiceTest {

    @Test
    void shouldRejectInvalidTicketsWithoutCallingClaude() {

        AnthropicClient client = mock(AnthropicClient.class);

        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        TicketService service = new TicketService(
                client,
                new TicketMetrics(registry)
        );

        for (String ticket : Arrays.asList(
                null, "", "   ", "a".repeat(4001))) {

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.analyzeTicket(ticket)
            );

            assertEquals(
                    HttpStatus.BAD_REQUEST,
                    exception.getStatusCode()
            );
        }

        verifyNoInteractions(client);
    }
}