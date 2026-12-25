package com.vishwambhar.claude.eval;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static com.vishwambhar.claude.eval.TicketGoldenDataset.EvalCase;
import static com.vishwambhar.claude.eval.TicketEvalRunner.*;

class TicketEvalRunnerTest {

    @Test
    void shouldEvaluateSuccessFailureAndError() {

        List<EvalCase> cases = List.of(
                new EvalCase("T1", "success", "TECHNICAL", "HIGH"),
                new EvalCase("T2", "failure", "BILLING", "LOW"),
                new EvalCase("T3", "error", "OTHER", "LOW")
        );

        TicketEvalRunner runner = new TicketEvalRunner();

        EvalReport report = runner.run(cases, input -> {

            return switch (input) {

                case "success" ->
                        new Prediction("TECHNICAL", "HIGH");

                case "failure" ->
                        new Prediction("OTHER", "LOW");

                default ->
                        throw new IllegalStateException("Simulated error");
            };
        });

        assertEquals(3, report.total());
        assertEquals(1, report.passed());
        assertEquals(1, report.mismatches());
        assertEquals(1, report.errors());

        assertFalse(report.passesGate());
    }
}