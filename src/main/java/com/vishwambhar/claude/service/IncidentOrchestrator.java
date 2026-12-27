package com.vishwambhar.claude.service;

import com.vishwambhar.claude.dto.AgentDtos.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.*;

@Service
public class IncidentOrchestrator {

    private static final Set<String> ALLOWED_SERVICES = Set.of(
            "employee-service",
            "payment-service",
            "task-service"
    );

    private static final long MAX_LATENCY_MS = 10_000;
    private static final int MAX_CALLS_PER_WORKER = 4;

    private final AgentService agentService;
    private final ExecutorService workerExecutor;

    public IncidentOrchestrator(
            AgentService agentService,
            @Qualifier("agentWorkerExecutor")
            ExecutorService workerExecutor) {

        this.agentService = agentService;
        this.workerExecutor = workerExecutor;
    }

    public record InvestigationRequest(
            List<String> services,
            boolean independent
    ) {}

    public record WorkerResult(
            List<String> services,
            AgentRunResponse response,
            String failure
    ) {}

    public record InvestigationReport(
            String mode,
            boolean reliabilityFloorPassed,
            long durationMs,
            int observedApiCalls,
            long observedInputTokens,
            long observedOutputTokens,
            boolean usageComplete,
            List<String> violations,
            List<WorkerResult> workers
    ) {}

    public InvestigationReport investigate(
            InvestigationRequest request) {

        List<String> services = request.services();

        validateServices(services);

        long started = System.nanoTime();

        boolean parallel = request.independent()
                && services.size() > 1;

        List<WorkerResult> results = new ArrayList<>();

        if (parallel) {

            List<CompletableFuture<WorkerResult>> futures =
                    new ArrayList<>();

            for (String service : services) {
                futures.add(submitWorker(List.of(service)));
            }

            for (var future : futures) {
                results.add(future.join());
            }

        } else {

            results.add(runWorker(services));
        }

        long durationMs = TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - started
        );

        List<String> violations =
                assess(results, durationMs);

        var responses = results.stream()
                .map(WorkerResult::response)
                .filter(Objects::nonNull)
                .toList();

        return new InvestigationReport(
                parallel ? "MULTI_AGENT" : "SINGLE_AGENT",
                violations.isEmpty(),
                durationMs,
                responses.stream()
                        .mapToInt(AgentRunResponse::apiCalls).sum(),
                responses.stream()
                        .mapToLong(AgentRunResponse::inputTokens).sum(),
                responses.stream()
                        .mapToLong(AgentRunResponse::outputTokens).sum(),
                responses.size() == results.size(),
                violations,
                results
        );
    }

    private CompletableFuture<WorkerResult> submitWorker(
            List<String> services) {

        try {
            return CompletableFuture.supplyAsync(
                    () -> runWorker(services),
                    workerExecutor
            );
        } catch (RejectedExecutionException e) {

            return CompletableFuture.completedFuture(
                    new WorkerResult(
                            services, null, "WORKER_QUEUE_FULL")
            );
        }
    }

    private WorkerResult runWorker(List<String> services) {

        String prompt = """
                Investigate these services: %s.

                Retrieve current health and application logs
                for every listed service.

                Report findings for each service.
                Do not fabricate missing information.
                """.formatted(String.join(", ", services));

        try {

            AgentRunResponse response = agentService.run(
                    new AgentRequest(prompt)
            );

            return new WorkerResult(services, response, null);

        } catch (RuntimeException e) {

            return new WorkerResult(
                    services, null, "WORKER_FAILED"
            );
        }
    }

    private void validateServices(List<String> services) {

        if (services == null
                || services.isEmpty()
                || services.size() > 2
                || services.stream().anyMatch(
                        s -> s == null || !ALLOWED_SERVICES.contains(s))
                || new HashSet<>(services).size() != services.size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide one or two distinct supported services"
            );
        }
    }

    static List<String> assess(
            List<WorkerResult> workers,
            long durationMs) {

        List<String> violations = new ArrayList<>();

        if (durationMs > MAX_LATENCY_MS) {
            violations.add("LATENCY_LIMIT_EXCEEDED");
        }

        for (WorkerResult worker : workers) {

            AgentRunResponse response = worker.response();

            if (response == null) {
                violations.add(worker.failure()
                        + ": " + worker.services());
                continue;
            }

            if (!"COMPLETED".equals(response.status())) {
                violations.add("WORKER_NOT_COMPLETED: "
                        + worker.services());
            }

            if (response.apiCalls() < 1
                    || response.apiCalls() > MAX_CALLS_PER_WORKER) {

                violations.add("INVALID_API_CALL_COUNT");
            }

            for (String service : worker.services()) {

                if (!hasEvidence(response, service,
                        "get_service_health")) {
                    violations.add("MISSING_HEALTH: " + service);
                }

                if (!hasEvidence(response, service,
                        "get_application_logs")) {
                    violations.add("MISSING_LOGS: " + service);
                }
            }
        }

        return violations;
    }

    private static boolean hasEvidence(
            AgentRunResponse response,
            String service,
            String toolName) {

        return response.toolExecutions().stream()
                .anyMatch(tool ->
                        !tool.error()
                        && toolName.equals(tool.toolName())
                        && service.equals(tool.serviceName())
                        && tool.result() != null
                        && !tool.result().isBlank()
                );
    }
}