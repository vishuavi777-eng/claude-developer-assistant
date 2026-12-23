package com.vishwambhar.claude.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.UserMessageParam;
import com.vishwambhar.claude.dto.ChatRequest;
import com.vishwambhar.claude.dto.ChatResponse;
import com.vishwambhar.claude.dto.HistoryMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.anthropic.models.messages.MessageParam;
import java.util.ArrayList;
import java.util.List;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import com.anthropic.models.messages.ThinkingConfigDisabled;
import com.anthropic.models.messages.ThinkingConfigEnabled;

import java.util.stream.Collectors;

import com.anthropic.core.http.StreamResponse;
import com.anthropic.helpers.MessageAccumulator;
import com.anthropic.models.messages.RawMessageStreamEvent;
import java.util.function.Consumer;

@Service
public class ClaudeService {

    private final AnthropicClient client;

    @Value("${anthropic.model}")
    private String model;

    @Value("${anthropic.max-tokens}")
    private long maxTokens;

    @Value("${anthropic.system-prompt}")
    private String systemPrompt;

    @Value("${anthropic.allowed-models}")
    private List<String> allowedModels;

    private final ConversationService conversationService;

    public ClaudeService(
            AnthropicClient client,
            ConversationService conversationService
    ) {
        this.client = client;
        this.conversationService = conversationService;
    }

    private Message executeStreaming(
            MessageCreateParams params,
            Consumer<String> onDelta
    ) {

        MessageAccumulator accumulator =
                MessageAccumulator.create();

        try (StreamResponse<RawMessageStreamEvent> stream =
                     client.messages().createStreaming(params)) {

            stream.stream()
                    .peek(accumulator::accumulate)
                    .flatMap(event ->
                            event.contentBlockDelta().stream())
                    .flatMap(deltaEvent ->
                            deltaEvent.delta().text().stream())
                    .forEach(textDelta ->
                            onDelta.accept(textDelta.text()));
        }

        return accumulator.message();
    }

    public ChatResponse chat(
            ChatRequest request
    ) {
        return chat(request, null);
    }

    public ChatResponse chat(
            ChatRequest request,
            Consumer<String> onDelta
    ) {

        String selectedModel = resolveModel(request.model());
        Long selectedMaxToken = resolveMaxTokens(request.maxTokens());
        validateTemperature(null);

        // 1. Retrieve existing conversation history
        List<MessageParam> history =
                conversationService.getHistory(request.sessionId());

        synchronized (history) {

            // 2. Create current user message

            MessageParam userMessage = MessageParam.ofUser(request.prompt());

            // 3. Prepare request history
            List<MessageParam> requestMessages =
                    new ArrayList<>(history);

            requestMessages.add(userMessage);

            // 4. Build Claude API request

            MessageCreateParams.Builder builder =
                    MessageCreateParams.builder()
                            .model(selectedModel)
                            .maxTokens(selectedMaxToken)
                            .system(systemPrompt)
                            .messages(requestMessages);

            configureThinking(
                    builder,
                    request.thinkingMode(),
                    request.thinkingBudget()
            );

            MessageCreateParams params = builder.build();

            // 5. Call Claude API
            Message message;

            if (onDelta == null) {
                message = client.messages().create(params);
            } else {
                message = executeStreaming(params, onDelta);
            }

            // 6. Extract text response
            String response = message.content()
                    .stream()
                    .flatMap(block -> block.text().stream())
                    .map(block -> block.text())
                    .collect(Collectors.joining("\n"));

            message.content().forEach(block -> {

                if (block.isThinking()) {
                    System.out.println("Thinking block received");
                }

                if (block.isText()) {
                    System.out.println("Text block received");
                }

                if (block.isRedactedThinking()) {
                    System.out.println("Redacted thinking block received");
                }
            });

            // 7. Create assistant message
            MessageParam assistantMessage = MessageParam.ofAssistant(response);

            // 8. Save successful conversation turn
            String stopReason = message.stopReason()
                    .map(reason -> reason.toString())
                    .orElse("unknown");

            if ("end_turn".equals(stopReason)) {

                history.add(userMessage);
                history.add(assistantMessage);

                conversationService.trimHistory(history);
            }

            // 9. Return response
            return new ChatResponse(
                    message.id(),
                    message.model().toString(),
                    response,
                    stopReason,
                    message.usage().inputTokens(),
                    message.usage().outputTokens()
            );
        }
    }

    public List<HistoryMessage> getHistory(String sessionId) {

        return conversationService.inspectHistory(sessionId)
                .stream()
                .map(messageParam -> {
                    if (messageParam.isUser()) {
                        return new HistoryMessage("user", messageParam.asUser().content().asString());
                    } else if (messageParam.isAssistant()) {
                        return new HistoryMessage("assistant", messageParam.asAssistant().content().asString());
                    } else {
                        return new HistoryMessage("system", messageParam.asSystem().content().asString());
                    }
                })
                .collect(Collectors.toList());
    }

    public void resetHistory(String sessionId) {

        conversationService.resetHistory(sessionId);
    }

    private String resolveModel(String requestedModel) {

        if (requestedModel == null || requestedModel.isBlank()) {
            return model;
        }

        if (!allowedModels.contains(requestedModel)) {
            throw new IllegalArgumentException(
                    "Unsupported model: " + requestedModel
            );
        }

        return requestedModel;
    }

    private Long resolveMaxTokens(Long maxTokens) {

        if (maxTokens == null) {
            return this.maxTokens;
        }

        if (maxTokens <= 0.0) {

            throw new IllegalArgumentException(
                    "Max token must be greater than 0"
            );
        }

        return maxTokens;
    }

    private void validateTemperature(Double temperature) {

        if (temperature == null) {
            return;
        }

        if (!Double.isFinite(temperature)
                || temperature < 0.0
                || temperature > 1.0) {

            throw new IllegalArgumentException(
                    "Temperature must be between 0.0 and 1.0"
            );
        }
    }

    private void configureThinking(
            MessageCreateParams.Builder builder,
            String thinkingMode,
            Long thinkingBudget) {

        if (thinkingMode == null) {
            return;
        }

        switch (thinkingMode) {

            case "disabled":
                builder.thinking(
                        ThinkingConfigDisabled.builder()
                                .build()
                );
                break;

            case "adaptive":
                builder.thinking(
                        ThinkingConfigAdaptive.builder()
                                .build()
                );
                break;

            case "enabled":

                if (thinkingBudget == null
                        || thinkingBudget < 1024) {
                    throw new IllegalArgumentException(
                            "Thinking budget must be at least 1024"
                    );
                }

                builder.thinking(
                        ThinkingConfigEnabled.builder()
                                .budgetTokens(thinkingBudget)
                                .build()
                );
                break;

            default:
                throw new IllegalArgumentException(
                        "Invalid thinking mode"
                );
        }
    }
}