package com.vishwambhar.claude.dto;

import java.util.List;
import java.util.Map;

public class BatchDtos {

    public record BatchItem(
            String customId,
            String prompt
    ) {}

    public record BatchRequest(
            List<BatchItem> requests
    ) {}

    public record BatchStatusResponse(
            String batchId,
            String processingStatus,
            Map<String, Long> requestCounts
    ) {}

    public record BatchItemResponse(
            String customId,
            String status,
            String response,
            String stopReason,
            Long inputTokens,
            Long outputTokens,
            String errorCategory
    ) {}
}