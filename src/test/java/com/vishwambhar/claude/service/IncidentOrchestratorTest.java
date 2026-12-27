package com.vishwambhar.claude.service;

import com.vishwambhar.claude.dto.AgentDtos.*;
import com.vishwambhar.claude.service.IncidentOrchestrator.*;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IncidentOrchestratorTest {

    private final AgentService agentService =
            mock(AgentService.class);

    private final ExecutorService executor =
            Executors.newFixedThreadPool(2);

    private final IncidentOrchestrator orchestrator =
            new IncidentOrchestrator(agentService, executor);

    @AfterEach
    void cleanup() {
        executor.shutdownNow();
    }

    @Test
    void shouldUseSingleAgent() {

        when(agentService.run(any()))
                .thenReturn(success("employee-service"));

        var report = orchestrator.investigate(
                new InvestigationRequest(
                        List.of("employee-service"), false)
        );

        assertEquals("SINGLE_AGENT", report.mode());
        assertTrue(report.reliabilityFloorPassed());

        verify(agentService, times(1)).run(any());
    }

    @Test
    void shouldRunIndependentWorkersConcurrently() {

        CountDownLatch latch = new CountDownLatch(2);

        when(agentService.run(any()))
                .thenAnswer(invocation -> {

                    AgentRequest request =
                            invocation.getArgument(0);

                    latch.countDown();

                    assertTrue(latch.await(
                            3, TimeUnit.SECONDS));

                    String service = request.prompt()
                            .contains("employee-service")
                            ? "employee-service"
                            : "payment-service";

                    return success(service);
                });

        var report = orchestrator.investigate(
                new InvestigationRequest(
                        List.of("employee-service",
                                "payment-service"), true)
        );

        assertEquals("MULTI_AGENT", report.mode());
        assertEquals(2, report.workers().size());
        assertEquals(4, report.observedApiCalls());
        assertTrue(report.reliabilityFloorPassed());

        verify(agentService, times(2)).run(any());

        assertTrue(IncidentOrchestrator.assess(
                report.workers(), 10_001
        ).contains("LATENCY_LIMIT_EXCEEDED"));
    }

    @Test
    void shouldNotPassFloorWhenOneWorkerFails() {

        when(agentService.run(any()))
                .thenAnswer(invocation -> {

                    AgentRequest request =
                            invocation.getArgument(0);

                    if (request.prompt()
                            .contains("payment-service")) {
                        throw new IllegalStateException();
                    }

                    return success("employee-service");
                });

        var report = orchestrator.investigate(
                new InvestigationRequest(
                        List.of("employee-service",
                                "payment-service"), true)
        );

        assertFalse(report.reliabilityFloorPassed());
        assertFalse(report.usageComplete());
        assertNotNull(report.workers().get(0).response());
        assertEquals("WORKER_FAILED",
                report.workers().get(1).failure());
    }

    private AgentRunResponse success(String service) {

        return new AgentRunResponse(
                "mock-message",
                "claude-haiku-5-5",
                "Investigation completed.",
                "end_turn",
                "COMPLETED",
                2,
                List.of(
                        evidence(service, "get_service_health"),
                        evidence(service, "get_application_logs")
                ),
                1000,
                100
        );
    }

    private ToolExecution evidence(
            String service, String toolName) {

        return new ToolExecution(
                toolName,
                toolName,
                service,
                null,
                "Mock evidence",
                false,
                1,
                "test-worker",
                0,
                500
        );
    }
}