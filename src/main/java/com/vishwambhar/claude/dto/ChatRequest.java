package com.vishwambhar.claude.dto;

public record ChatRequest(
        String sessionId,
        String prompt,
        String model,
        String thinkingMode,
        Long thinkingBudget,
        Long maxTokens
) {
}