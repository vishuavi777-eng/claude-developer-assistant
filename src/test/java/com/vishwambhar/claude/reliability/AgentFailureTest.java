package com.vishwambhar.claude.reliability;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;

import com.vishwambhar.claude.dto.AgentDtos.*;
import com.vishwambhar.claude.memory.AgentSessionMemory;
import com.vishwambhar.claude.service.AgentService;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class AgentFailureTest {

    private final List<String> requests =
            new CopyOnWriteArrayList<>();

    private AgentRunResponse runAgent(String... replies)
            throws IOException {

        requests.clear();

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        server.createContext("/v1/messages", exchange -> {

            try {

                requests.add(new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8
                ));

                int index = Math.min(
                        requests.size() - 1,
                        replies.length - 1
                );

                byte[] body = replies[index]
                        .getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );

                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);

            } finally {

                exchange.close();
            }
        });

        server.start();

        AnthropicClient client = AnthropicOkHttpClient.builder()
                .apiKey("local-test-key-not-real")
                .baseUrl("http://127.0.0.1:"
                        + server.getAddress().getPort())
                .maxRetries(0)
                .build();

        var executor = Executors.newFixedThreadPool(4);

        try {

            AgentService service = new AgentService(
                    client,
                    executor,
                    new AgentSessionMemory()
            );

            ReflectionTestUtils.setField(
                    service, "model", "claude-haiku-5-5"
            );

            return service.run(
                    new AgentRequest("Check service and incident.")
            );

        } finally {

            executor.shutdownNow();
            client.close();
            server.stop(0);
        }
    }

    private String message(
            String stopReason,
            String content
    ) {

        return """
            {
              "id": "msg_test",
              "type": "message",
              "role": "assistant",
              "model": "claude-haiku-5-5",
              "content": %s,
              "stop_reason": "%s",
              "stop_sequence": null,
              "usage": {
                "input_tokens": 100,
                "output_tokens": 20
              }
            }
            """.formatted(content, stopReason);
    }

    @Test
    void shouldHandlePartialToolFailure()
            throws IOException {

        String toolCalls = message("tool_use", """
            [
              {
                "type": "tool_use",
                "id": "toolu_health",
                "name": "get_service_health",
                "input": {"serviceName": "payment-service"}
              },
              {
                "type": "tool_use",
                "id": "toolu_incident",
                "name": "get_incident_details",
                "input": {"incidentId": "INC-0000"}
              }
            ]
            """);

        String finalAnswer = message("end_turn", """
            [
              {
                "type": "text",
                "text": "Payment service is degraded. Incident details are unavailable."
              }
            ]
            """);

        AgentRunResponse result = runAgent(
                toolCalls,
                finalAnswer
        );

        assertEquals("PARTIAL_FAILURE", result.status());
        assertEquals(2, result.apiCalls());
        assertEquals(2, result.toolExecutions().size());

        assertFalse(result.toolExecutions().get(0).error());
        assertTrue(result.toolExecutions().get(1).error());

        assertEquals(2, requests.size());

        System.out.println(
                "Partial failure status: " + result.status()
        );
    }

    @Test
    void shouldStopOnModelRefusal()
            throws IOException {

        AgentRunResponse result = runAgent(
                message("refusal", "[]")
        );

        assertEquals("REFUSED", result.status());
        assertEquals(1, result.apiCalls());
        assertEquals(1, requests.size());

        assertTrue(result.toolExecutions().isEmpty());
        assertFalse(result.response().isBlank());

        System.out.println(
                "Refusal status: " + result.status()
        );
    }

    @Test
    void shouldDetectIncompleteResponse()
            throws IOException {

        AgentRunResponse result = runAgent(
                message("max_tokens", """
                    [
                      {
                        "type": "text",
                        "text": "The investigation shows"
                      }
                    ]
                    """)
        );

        assertEquals("INCOMPLETE", result.status());
        assertEquals(1, requests.size());
    }
}