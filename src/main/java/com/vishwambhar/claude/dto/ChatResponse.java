package com.vishwambhar.claude.dto;

public record ChatResponse(
        String messageId,
        String model,
        String response,
        String stopReason,
        long inputTokens,
        long outputTokens
) {
}