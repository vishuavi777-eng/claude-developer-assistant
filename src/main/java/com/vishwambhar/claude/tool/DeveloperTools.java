package com.vishwambhar.claude.tool;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;

import java.util.List;
import java.util.Map;

public final class DeveloperTools {

    private DeveloperTools() {
    }

    public static Tool applicationLogsTool() {

        return Tool.builder()
                .name("get_application_logs")
                .description("""
                        Retrieve application logs for a service
                        when investigating runtime failures,
                        exceptions or application errors.

                        Do not use this tool for general
                        programming or conceptual questions.
                        """)
                .strict(true)
                .inputSchema(
                        Tool.InputSchema.builder()
                                .properties(
                                        Tool.InputSchema.Properties.builder()
                                                .putAdditionalProperty(
                                                        "serviceName",
                                                        JsonValue.from(Map.of(
                                                                "type", "string",
                                                                "description",
                                                                "Name of the application service",
                                                                "enum", List.of(
                                                                        "employee-service",
                                                                        "payment-service",
                                                                        "task-service"
                                                                )
                                                        ))
                                                )
                                                .build()
                                )
                                .required(List.of("serviceName"))
                                .putAdditionalProperty(
                                        "additionalProperties",
                                        JsonValue.from(false)
                                )
                                .build()
                )
                .build();
    }

    public static Tool serviceHealthTool() {

        return singleStringTool(
                "get_service_health",
                """
                Check the current health and availability
                of an application service.
    
                Do not use for retrieving historical logs
                or incident details.
                """,
                "serviceName",
                Map.of(
                        "type", "string",
                        "enum", List.of(
                                "employee-service",
                                "payment-service",
                                "task-service"
                        )
                )
        );
    }

    public static Tool incidentDetailsTool() {

        return singleStringTool(
                "get_incident_details",
                """
                Retrieve detailed information for a known incident ID.
    
                Use only when an incident ID is supplied by the user
                or obtained from a previous tool result.
    
                Never guess an incident ID.
                Do not use for general application logs.
                """,
                "incidentId",
                Map.of(
                        "type", "string",
                        "description", "Existing incident reference ID"
                )
        );
    }

    private static Tool singleStringTool(
            String name,
            String description,
            String parameterName,
            Map<String, Object> propertySchema) {

        return Tool.builder()
                .name(name)
                .description(description)
                .strict(true)
                .inputSchema(
                        Tool.InputSchema.builder()
                                .properties(
                                        Tool.InputSchema.Properties.builder()
                                                .putAdditionalProperty(
                                                        parameterName,
                                                        JsonValue.from(propertySchema)
                                                )
                                                .build()
                                )
                                .required(List.of(parameterName))
                                .putAdditionalProperty(
                                        "additionalProperties",
                                        JsonValue.from(false)
                                )
                                .build()
                )
                .build();
    }


    /**
     *
     * Tool Execution Methods
     */


    public static String getApplicationLogs(String serviceName) {

        if (serviceName == null) {
            throw new IllegalArgumentException(
                    "Service name is required"
            );
        }

        return switch (serviceName) {

            case "employee-service" -> """
                [INFO] POST /api/employees
                [INFO] Incident reference: INC-7421
                [ERROR] DataIntegrityViolationException
                Duplicate entry for employee email.
                Constraint: uk_employee_email
                [ERROR] Transaction rolled back.
                """;

            case "payment-service" -> """
                [INFO] Processing payment request.
                [INFO] Incident reference: INC-8392
                [ERROR] SocketTimeoutException
                Payment gateway connection timed out.
                [WARN] Payment status is pending.
                """;

            case "task-service" -> """
                [INFO] Creating new task.
                [INFO] Incident reference: INC-5168
                [ERROR] FeignException: 503
                Employee service is unavailable.
                [ERROR] Employee validation failed.
                """;

            default -> throw new IllegalArgumentException(
                    "Unsupported service: " + serviceName
            );
        };
    }

    public static String getServiceHealth(String serviceName) {

        if (serviceName == null) {
            throw new IllegalArgumentException(
                    "Service name is required"
            );
        }

        return switch (serviceName) {

            case "employee-service" -> """
                Status: UP
                Database: UP
                Response time: 120ms
                """;

            case "payment-service" -> """
                Status: DEGRADED
                Database: UP
                Payment Gateway: DOWN
                """;

            case "task-service" -> """
                Status: UP
                Database: UP
                Employee Service Dependency: UP
                """;

            default -> throw new IllegalArgumentException(
                    "Unsupported service: " + serviceName
            );
        };
    }

    public static String getIncidentDetails(String incidentId) {

        if (incidentId == null) {
            throw new IllegalArgumentException(
                    "Incident ID is required"
            );
        }

        return switch (incidentId) {

            case "INC-7421" -> """
                Incident: Duplicate employee email
                Priority: MEDIUM
                Assigned team: Employee Backend Team
                Status: OPEN
                """;

            case "INC-8392" -> """
                Incident: Payment gateway timeout
                Priority: HIGH
                Assigned team: Payment Integration Team
                Status: INVESTIGATING
                """;

            case "INC-5168" -> """
                Incident: Employee service unavailable
                Priority: HIGH
                Assigned team: Platform Support Team
                Status: RESOLVED
                """;

            default -> throw new IllegalArgumentException(
                    "Incident not found: " + incidentId
            );
        };
    }
}