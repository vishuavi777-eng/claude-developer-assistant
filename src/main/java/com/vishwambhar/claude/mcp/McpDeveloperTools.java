package com.vishwambhar.claude.mcp;

import com.vishwambhar.claude.tool.DeveloperTools;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
@Profile("mcp")
public class McpDeveloperTools {

    /*@McpTool(
        name = "get_application_logs",
        description = "Get application logs for a supported service",
        annotations = @McpTool.McpAnnotations(
            readOnlyHint = true
        )
    )*/
    public String getApplicationLogs(
            /*@McpToolParam(
                description = "employee-service, payment-service or task-service",
                required = true
            )*/
            String serviceName) {

        return String.valueOf(
            DeveloperTools.getApplicationLogs(serviceName)
        );
    }

    /*@McpTool(
        name = "get_service_health",
        description = "Get health and status of a supported service",
        annotations = @McpTool.McpAnnotations(
            readOnlyHint = true
        )
    )*/
    public String getServiceHealth(
            /*@McpToolParam(
                description = "employee-service, payment-service or task-service",
                required = true
            )*/
            String serviceName) {

        return String.valueOf(
            DeveloperTools.getServiceHealth(serviceName)
        );
    }

    /*@McpTool(
        name = "get_incident_details",
        description = "Get detailed information about an incident",
        annotations = @McpTool.McpAnnotations(
            readOnlyHint = true
        )
    )*/
    public String getIncidentDetails(
            /*@McpToolParam(
                description = "Incident ID, for example INC-7421",
                required = true
            )*/
            String incidentId) {

        return String.valueOf(
            DeveloperTools.getIncidentDetails(incidentId)
        );
    }

    @Bean
    public List<SyncToolSpecification> mcpTools() {

        return List.of(
                createTool(
                        "get_application_logs",
                        "Get application logs for a service",
                        "serviceName",
                        this::getApplicationLogs
                ),
                createTool(
                        "get_service_health",
                        "Get health status of a service",
                        "serviceName",
                        this::getServiceHealth
                ),
                createTool(
                        "get_incident_details",
                        "Get details of an incident",
                        "incidentId",
                        this::getIncidentDetails
                )
        );
    }

    private SyncToolSpecification createTool(
            String name,
            String description,
            String parameterName,
            Function<String, String> handler) {

        Map<String, Object> inputSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        parameterName, Map.of("type", "string")
                ),
                "required", List.of(parameterName),
                "additionalProperties", false
        );

        McpSchema.Tool tool = McpSchema.Tool
                .builder(name, inputSchema)
                .description(description)
                .build();

        return SyncToolSpecification.builder()
                .tool(tool)
                .callHandler((exchange, request) -> {

                    String argument = (String) request
                            .arguments()
                            .get(parameterName);

                    String result = handler.apply(argument);

                    return McpSchema.CallToolResult.builder()
                            .content(List.of(
                                    new McpSchema.TextContent(result)
                            ))
                            .isError(false)
                            .build();
                })
                .build();
    }
}