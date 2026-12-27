package com.vishwambhar.claude.eval;

import com.vishwambhar.claude.service.TicketService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Comparator;
import java.util.List;

import static com.vishwambhar.claude.eval.TicketGoldenDataset.EvalCase;
import static com.vishwambhar.claude.eval.TicketEvalRunner.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@EnabledIfSystemProperty(
        named = "runLiveEvals",
        matches = "true"
)
class ModelComparisonLiveTest {

    @Autowired
    private TicketService ticketService;

    record ModelPricing(
            String model,
            double inputPrice,
            double outputPrice
    ) {}

    record BenchmarkResult(
            String model,
            double accuracy,
            double avgLatencyMs,
            double estimatedCost,
            boolean qualified
    ) {}

    private final List<ModelPricing> models = List.of(

            new ModelPricing(
                    "claude-haiku-5-5", 0.10, 0.50
            ),

            new ModelPricing(
                    "claude-sonnet-5-6", 2.00, 10.00
            )
    );

    @Test
    void compareModels() {

        List<EvalCase> standardCases =
                TicketGoldenDataset.CASES.stream()
                        .filter(c -> !isPriority(c))
                        .toList();

        List<EvalCase> priorityCases =
                TicketGoldenDataset.CASES.stream()
                        .filter(this::isPriority)
                        .toList();

        compareWorkload("STANDARD", standardCases, 87.5);
        compareWorkload("PRIORITY", priorityCases, 100.0);
    }

    private boolean isPriority(EvalCase test) {

        return test.id().equals("TC01")
                || test.id().equals("TC05");
    }

    private void compareWorkload(
            String workload,
            List<EvalCase> cases,
            double minimumAccuracy
    ) {

        System.out.println("\nWorkload: " + workload);

        List<BenchmarkResult> results = models.stream()
                .map(model -> benchmark(
                        model, cases, minimumAccuracy
                ))
                .toList();

        for (BenchmarkResult result : results) {

            System.out.printf(
                    "%s | accuracy=%.2f%% | avgLatency=%.0fms"
                    + " | estimatedCost=$%.6f | qualified=%s%n",
                    result.model(),
                    result.accuracy(),
                    result.avgLatencyMs(),
                    result.estimatedCost(),
                    result.qualified()
            );
        }

        String recommended = results.stream()
                .filter(BenchmarkResult::qualified)
                .min(Comparator
                        .comparingDouble(BenchmarkResult::estimatedCost)
                        .thenComparingDouble(BenchmarkResult::avgLatencyMs))
                .map(BenchmarkResult::model)
                .orElse("NONE");

        System.out.println(
                "Recommended model for " + workload
                        + ": " + recommended
        );
    }

    private BenchmarkResult benchmark(
            ModelPricing pricing,
            List<EvalCase> cases,
            double minimumAccuracy
    ) {

        long[] tokens = {0, 0};

        TicketEvalRunner runner = new TicketEvalRunner();

        EvalReport report = runner.run(cases, input -> {

            var response = ticketService.analyzeTicket(
                    input, pricing.model()
            );

            tokens[0] += response.inputTokens();
            tokens[1] += response.outputTokens();

            if (!TicketCodeGrader.passes(response.analysis())) {
                throw new IllegalStateException(
                        "Code-based grading failed"
                );
            }

            return new Prediction(
                    response.analysis().category,
                    response.analysis().urgency
            );
        });

        double cost = (
                tokens[0] * pricing.inputPrice()
                + tokens[1] * pricing.outputPrice()
        ) / 1_000_000.0;

        double avgLatency =
                report.durationMs() / (double) report.total();

        boolean qualified =
                report.errors() == 0
                && report.passRate() >= minimumAccuracy
                && avgLatency <= 10_000;

        return new BenchmarkResult(
                pricing.model(),
                report.passRate(),
                avgLatency,
                cost,
                qualified
        );
    }
}