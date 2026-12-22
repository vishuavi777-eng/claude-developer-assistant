package com.vishwambhar.claude.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.vishwambhar.claude.dto.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
public class ClaudeService {

    private final AnthropicClient client;

    @Value("${anthropic.model}")
    private String model;

    @Value("${anthropic.max-tokens}")
    private long maxTokens;

    public ClaudeService(AnthropicClient client) {
        this.client = client;
    }

    public ChatResponse chat(String prompt) {

        MessageCreateParams params =
                MessageCreateParams.builder()
                        .model(model)
                        .maxTokens(maxTokens)
                        .addUserMessage(prompt)
                        .build();

        Message message = client.messages().create(params);

        String response = message.content()
                .stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .collect(Collectors.joining("\n"));

        return new ChatResponse(
                message.id(),
                message.model().toString(),
                response,
                message.stopReason()
                        .map(reason -> reason.toString())
                        .orElse("unknown"),
                message.usage().inputTokens(),
                message.usage().outputTokens()
        );
    }
}