package com.vishwambhar.claude.reliability;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SdkRetryTest {

    private final AtomicInteger attempts = new AtomicInteger();

    private Message execute(int... statuses) throws IOException {

        attempts.set(0);

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        long start = System.nanoTime();

        server.createContext("/v1/messages", exchange -> {

            try {

                exchange.getRequestBody().readAllBytes();

                int attempt = attempts.incrementAndGet();

                int status = statuses[
                        Math.min(attempt - 1, statuses.length - 1)
                ];

                System.out.printf(
                        "Attempt %d | HTTP %d | elapsedMs=%d%n",
                        attempt,
                        status,
                        (System.nanoTime() - start) / 1_000_000
                );

                String body;

                if (status == 200) {

                    body = """
                        {
                          "id": "msg_test",
                          "type": "message",
                          "role": "assistant",
                          "model": "claude-haiku-5-5",
                          "content": [
                            {"type": "text", "text": "ok"}
                          ],
                          "stop_reason": "end_turn",
                          "stop_sequence": null,
                          "usage": {
                            "input_tokens": 10,
                            "output_tokens": 1
                          }
                        }
                        """;

                } else {

                    String errorType = switch (status) {
                        case 401 -> "authentication_error";
                        case 429 -> "rate_limit_error";
                        default -> "api_error";
                    };

                    body = """
                        {
                          "type": "error",
                          "error": {
                            "type": "%s",
                            "message": "Simulated API error"
                          }
                        }
                        """.formatted(errorType);

                    if (status == 429) {
                        exchange.getResponseHeaders().set(
                                "Retry-After", "1"
                        );
                    }
                }

                byte[] bytes =
                        body.getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );

                exchange.sendResponseHeaders(
                        status, bytes.length
                );

                exchange.getResponseBody().write(bytes);

            } finally {

                exchange.close();
            }
        });

        server.start();

        AnthropicClient client = AnthropicOkHttpClient.builder()
                .apiKey("local-test-key-not-real")
                .baseUrl("http://127.0.0.1:"
                        + server.getAddress().getPort())
                .maxRetries(2)
                .build();

        try {

            MessageCreateParams params =
                    MessageCreateParams.builder()
                            .model("claude-haiku-5-5")
                            .maxTokens(10L)
                            .addUserMessage("Hello")
                            .build();

            return client.messages().create(params);

        } finally {

            client.close();
            server.stop(0);
        }
    }

    @Test
    void shouldRecoverFromRateLimit() throws IOException {

        Message response = execute(429, 200);

        assertEquals(2, attempts.get());

        assertEquals(
                "ok",
                response.content().get(0)
                        .text().orElseThrow().text()
        );
    }

    @Test
    void shouldNotRetryAuthenticationFailure() {

        AnthropicServiceException error = assertThrows(
                AnthropicServiceException.class,
                () -> execute(401)
        );

        assertEquals(401, error.statusCode());
        assertEquals(1, attempts.get());
    }

    @Test
    void shouldStopAfterRetryLimit() {

        AnthropicServiceException error = assertThrows(
                AnthropicServiceException.class,
                () -> execute(503)
        );

        assertEquals(503, error.statusCode());
        assertEquals(3, attempts.get());
    }
}