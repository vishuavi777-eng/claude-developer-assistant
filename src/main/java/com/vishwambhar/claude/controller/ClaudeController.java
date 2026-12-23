package com.vishwambhar.claude.controller;

import com.anthropic.models.messages.MessageParam;
import com.vishwambhar.claude.dto.ChatRequest;
import com.vishwambhar.claude.dto.ChatResponse;
import com.vishwambhar.claude.dto.HistoryMessage;
import com.vishwambhar.claude.service.ClaudeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.beans.factory.annotation.Qualifier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.Executor;
import java.util.Map;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claude")
public class ClaudeController {

    private final ClaudeService claudeService;
    private final Executor streamingExecutor;


    public ClaudeController(
            ClaudeService claudeService,
            @Qualifier("streamingExecutor") Executor streamingExecutor
    ) {
        this.claudeService = claudeService;
        this.streamingExecutor = streamingExecutor;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return claudeService.chat(request);
    }

    @PostMapping(
            value = "/chat/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public SseEmitter chatStream(
            @RequestBody ChatRequest request
    ) {

        SseEmitter emitter = new SseEmitter(120_000L);

        streamingExecutor.execute(() -> {

            try {

                ChatResponse result = claudeService.chat(
                        request,
                        delta -> sendEvent(emitter, "delta", delta)
                );

                sendEvent(emitter, "done", Map.of(
                        "messageId", result.messageId(),
                        "model", result.model(),
                        "stopReason", result.stopReason(),
                        "inputTokens", result.inputTokens(),
                        "outputTokens", result.outputTokens()
                ));

                emitter.complete();

            } catch (UncheckedIOException ex) {
                // Client connection failed during a send.

            } catch (Exception ex) {

                emitter.completeWithError(ex);
            }
        });

        return emitter;
    }

    @GetMapping("/history/{sessionId}")
    public List<HistoryMessage> getHistory(
            @PathVariable String sessionId
    ) {
        return claudeService.getHistory(sessionId);
    }

    @DeleteMapping("/history/{sessionId}")
    public Map<String, String> resetHistory(
            @PathVariable String sessionId
    ) {
        claudeService.resetHistory(sessionId);

        return Map.of(
                "sessionId", sessionId,
                "message", "Conversation history cleared"
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleInvalidArgument(
            IllegalArgumentException exception
    ) {
        return Map.of(
                "error", exception.getMessage()
        );
    }


    private void sendEvent(
            SseEmitter emitter,
            String eventName,
            Object data
    ) {
        try {

            emitter.send(
                    SseEmitter.event()
                            .name(eventName)
                            .data(data)
            );

        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}