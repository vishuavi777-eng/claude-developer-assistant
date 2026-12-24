package com.vishwambhar.claude.dto;

public record MultimodalResponse(
        String messageId,
        String model,
        String fileName,
        String fileType,
        long fileSizeBytes,
        String response,
        String stopReason,
        long inputTokens,
        long outputTokens
) {}