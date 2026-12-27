package com.vishwambhar.claude.security;

import com.vishwambhar.claude.dto.AgentDtos.AgentRunResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.UUID;

public final class AgentAudit {

    private static final Logger log =
            LoggerFactory.getLogger("AI_AUDIT");

    private static final Set<String> SAFE_TOOLS = Set.of(
            "get_service_health",
            "get_application_logs",
            "get_incident_details"
    );

    private AgentAudit() {}

    public static void runStarted(UUID runId) {

        log.info(
                "event=RUN_STARTED runId={} actor=LOCAL_DEMO",
                runId
        );
    }

    public static void runFinished(
            UUID runId,
            AgentRunResponse response,
            long durationMs) {

        log.info(
                "event=RUN_FINISHED runId={} status={} " +
                "apiCalls={} inputTokens={} outputTokens={} durationMs={}",
                runId,
                response.status(),
                response.apiCalls(),
                response.inputTokens(),
                response.outputTokens(),
                durationMs
        );
    }

    public static void runFailed(UUID runId, long durationMs) {

        log.warn(
                "event=RUN_FAILED runId={} durationMs={}",
                runId,
                durationMs
        );
    }

    public static void permission(
            UUID runId,
            UUID actionId,
            String toolName,
            boolean allowed) {

        log.info(
                "event=TOOL_PERMISSION runId={} actionId={} " +
                "tool={} decision={}",
                runId,
                actionId,
                safeToolName(toolName),
                allowed ? "ALLOWED" : "DENIED"
        );
    }

    public static void toolFinished(
            UUID runId,
            UUID actionId,
            boolean error,
            long durationMs) {

        log.info(
                "event=TOOL_FINISHED runId={} actionId={} " +
                "outcome={} durationMs={}",
                runId,
                actionId,
                error ? "ERROR" : "SUCCESS",
                durationMs
        );
    }

    private static String safeToolName(String toolName) {

        return toolName != null && SAFE_TOOLS.contains(toolName)
                ? toolName
                : "UNKNOWN";
    }
}