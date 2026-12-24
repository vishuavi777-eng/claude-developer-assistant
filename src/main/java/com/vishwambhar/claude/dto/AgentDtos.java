package com.vishwambhar.claude.dto;

import java.util.List;

public final class AgentDtos {

    private AgentDtos() {
    }

    public record AgentRequest(
            String prompt
    ) {}

    public record ToolCall(
            String id,
            String name,
            String serviceName
    ) {}

    public record AgentPreviewResponse(
            String messageId,
            String model,
            String response,
            String stopReason,
            List<ToolCall> toolCalls,
            long inputTokens,
            long outputTokens
    ) {}

    public record ToolExecution(
            String toolUseId,
            String toolName,
            String serviceName,
            String incidentId,
            String result,
            boolean error,
            int round,
            String threadName,
            long startedAtMs,
            long finishedAtMs
    ) {}

    public record AgentRunResponse(
            String messageId,
            String model,
            String response,
            String stopReason,
            String status,
            int apiCalls,
            List<ToolExecution> toolExecutions,
            long inputTokens,
            long outputTokens
    ) {}
}