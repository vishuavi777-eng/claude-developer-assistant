package com.vishwambhar.claude.eval;

import java.util.List;
import java.util.Locale;

import static com.vishwambhar.claude.eval.TicketGoldenDataset.EvalCase;

public class TicketEvalRunner {

    public record Prediction(
            String category,
            String urgency
    ) {}

    @FunctionalInterface
    public interface Predictor {
        Prediction predict(String input) throws Exception;
    }

    public record EvalReport(
            int total,
            int passed,
            int errors,
            long durationMs
    ) {

        public int mismatches() {
            return total - passed - errors;
        }

        public double passRate() {
            return passed * 100.0 / total;
        }

        public boolean passesGate() {
            return errors == 0 && passRate() >= 87.5;
        }
    }

    public EvalReport run(
            List<EvalCase> cases,
            Predictor predictor
    ) {

        if (cases.isEmpty()) {
            throw new IllegalArgumentException(
                    "Evaluation dataset cannot be empty"
            );
        }

        int passed = 0;
        int errors = 0;

        long start = System.nanoTime();

        for (EvalCase test : cases) {

            String status;

            try {

                Prediction actual =
                        predictor.predict(test.input());

                boolean correct =
                        test.expectedCategory().equals(actual.category())
                        && test.expectedUrgency().equals(actual.urgency());

                if (correct) {
                    passed++;
                }

                status = correct ? "PASS" : "FAIL";

                System.out.printf(
                        "%s | %s | Expected: %s/%s | Actual: %s/%s%n",
                        test.id(),
                        status,
                        test.expectedCategory(),
                        test.expectedUrgency(),
                        actual.category(),
                        actual.urgency()
                );

            } catch (Exception e) {

                errors++;

                System.out.printf(
                        "%s | ERROR | %s%n",
                        test.id(),
                        e.getClass().getSimpleName()
                );
            }
        }

        long duration =
                (System.nanoTime() - start) / 1_000_000;

        EvalReport report = new EvalReport(
                cases.size(),
                passed,
                errors,
                duration
        );

        System.out.println("\n--- Evaluation Summary ---");

        System.out.println("Total: " + report.total());
        System.out.println("Passed: " + report.passed());
        System.out.println("Mismatches: " + report.mismatches());
        System.out.println("Errors: " + report.errors());

        System.out.printf(
                Locale.ROOT,
                "Pass Rate: %.2f%%%n",
                report.passRate()
        );

        System.out.println("Duration: " + report.durationMs() + " ms");

        System.out.println("Quality Gate: "
                + (report.passesGate() ? "PASSED" : "FAILED"));

        return report;
    }
}