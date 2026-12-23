package com.vishwambhar.claude.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.http.StreamResponse;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.batches.*;
import com.vishwambhar.claude.dto.BatchDtos.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class BatchService {

    private final AnthropicClient client;

    @Value("${anthropic.model}")
    private String model;

    @Value("${anthropic.system-prompt}")
    private String systemPrompt;

    public BatchService(AnthropicClient client) {
        this.client = client;
    }

    public BatchStatusResponse createBatch(BatchRequest request) {

        validate(request);

        BatchCreateParams.Builder builder =
                BatchCreateParams.builder();

        for (BatchItem item : request.requests()) {

            var params =
                    BatchCreateParams.Request.Params.builder()
                            .model(model)
                            .maxTokens(256L)
                            .system(systemPrompt)
                            .addUserMessage(item.prompt())
                            .build();

            var batchItem =
                    BatchCreateParams.Request.builder()
                            .customId(item.customId())
                            .params(params)
                            .build();

            builder.addRequest(batchItem);
        }

        MessageBatch batch = client.messages()
                .batches()
                .create(builder.build());

        return toStatusResponse(batch);
    }

    private void validate(BatchRequest request) {

        if (request == null
                || request.requests() == null
                || request.requests().isEmpty()
                || request.requests().size() > 10) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Batch must contain 1 to 10 requests"
            );
        }

        Set<String> ids = new HashSet<>();

        for (BatchItem item : request.requests()) {

            if (item == null
                    || item.customId() == null
                    || !item.customId().matches("[a-zA-Z0-9_-]{1,64}")
                    || item.prompt() == null
                    || item.prompt().isBlank()
                    || item.prompt().length() > 2000) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid batch item"
                );
            }

            if (!ids.add(item.customId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate customId"
                );
            }
        }
    }

    public BatchStatusResponse getStatus(String batchId) {

        MessageBatch batch = client.messages()
                .batches()
                .retrieve(batchId);

        return toStatusResponse(batch);
    }

    private BatchStatusResponse toStatusResponse(
            MessageBatch batch
    ) {

        var counts = batch.requestCounts();

        return new BatchStatusResponse(
                batch.id(),
                batch.processingStatus().toString(),
                Map.of(
                        "processing", counts.processing(),
                        "succeeded", counts.succeeded(),
                        "errored", counts.errored(),
                        "canceled", counts.canceled(),
                        "expired", counts.expired()
                )
        );
    }

    public List<BatchItemResponse> getResults(String batchId) {

        MessageBatch batch = client.messages()
                .batches()
                .retrieve(batchId);

        if (!batch.processingStatus()
                .equals(MessageBatch.ProcessingStatus.ENDED)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Batch processing has not finished"
            );
        }

        try (StreamResponse<MessageBatchIndividualResponse> stream =
                     client.messages()
                             .batches()
                             .resultsStreaming(batchId)) {

            return stream.stream()
                    .map(this::toItemResponse)
                    .toList();
        }
    }

    private BatchItemResponse toItemResponse(
            MessageBatchIndividualResponse entry
    ) {

        var result = entry.result();

        String status = result.type()
                .value()
                .name()
                .toLowerCase(Locale.ROOT);

        if ("succeeded".equals(status)) {

            Message message = result.asSucceeded().message();

            String response = message.content()
                    .stream()
                    .flatMap(block -> block.text().stream())
                    .map(block -> block.text())
                    .collect(Collectors.joining("\n"));

            return new BatchItemResponse(
                    entry.customId(),
                    status,
                    response,
                    message.stopReason()
                            .map(Object::toString)
                            .orElse("unknown"),
                    message.usage().inputTokens(),
                    message.usage().outputTokens(),
                    null
            );
        }

        String errorCategory = null;

        if ("errored".equals(status)) {

            errorCategory = result.asErrored()
                    .error()
                    .error()
                    .isInvalidRequestError()
                    ? "invalid_request"
                    : "other_error";
        }

        return new BatchItemResponse(
                entry.customId(),
                status,
                null,
                null,
                null,
                null,
                errorCategory
        );
    }
}