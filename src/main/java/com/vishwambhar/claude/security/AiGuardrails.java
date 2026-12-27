package com.vishwambhar.claude.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

public final class AiGuardrails {

    private AiGuardrails() {}

    private static final Set<String> ALLOWED_SERVICES =
            Set.of(
                    "employee-service",
                    "payment-service",
                    "task-service"
            );

    public static String requirePrompt(
            String prompt, int maxLength) {

        if (prompt == null
                || prompt.isBlank()
                || prompt.length() > maxLength) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid prompt"
            );
        }

        boolean invalidCharacters = prompt.chars()
                .anyMatch(c ->
                        Character.isISOControl(c)
                        && c != '\n'
                        && c != '\r'
                        && c != '\t'
                );

        if (invalidCharacters) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid control characters"
            );
        }

        return prompt;
    }

    public static void requireReadOnlyTool(
            String toolName,
            String serviceName,
            String incidentId) {

        if (toolName == null) {
            throw new IllegalArgumentException(
                    "Tool execution denied");
        }

        boolean allowed = switch (toolName) {

            case "get_application_logs",
                 "get_service_health" ->

                    serviceName != null
                    && ALLOWED_SERVICES.contains(serviceName)
                    && incidentId == null;

            case "get_incident_details" ->

                    serviceName == null
                    && incidentId != null
                    && incidentId.matches("INC-[0-9]{4}");

            default -> false;
        };

        if (!allowed) {
            throw new IllegalArgumentException(
                    "Tool execution denied");
        }
    }

    public static String escapeXml(String value) {

        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public static String reference(
            String source, String content) {

        return """
                <reference>
                    <source>%s</source>
                    <content>%s</content>
                </reference>
                """.formatted(
                        escapeXml(source),
                        escapeXml(content)
                );
    }

    public static String question(String question) {

        return "<question>"
                + escapeXml(question)
                + "</question>";
    }
}