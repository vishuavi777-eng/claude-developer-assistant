package com.vishwambhar.claude.eval;

import java.util.List;

public class TicketGoldenDataset {

    public record EvalCase(
            String id,
            String input,
            String expectedCategory,
            String expectedUrgency
    ) {}

    public static final List<EvalCase> CASES = List.of(

        new EvalCase("TC01",
                "Employee service is down in production. All users are blocked.",
                "ESCALATION", "HIGH"),

        new EvalCase("TC02",
                "Application occasionally displays a minor UI error.",
                "TECHNICAL", "LOW"),

        new EvalCase("TC03",
                "My payment was deducted twice. Please resolve this soon.",
                "BILLING", "MEDIUM"),

        new EvalCase("TC04",
                "Please send me a copy of last month's invoice. No hurry.",
                "BILLING", "LOW"),

        new EvalCase("TC05",
                "Multiple complaints are unresolved. I need a supervisor immediately.",
                "ESCALATION", "HIGH"),

        new EvalCase("TC06",
                "Please escalate my unresolved complaint to a manager this week.",
                "ESCALATION", "MEDIUM"),

        new EvalCase("TC07",
                "Please share your office working hours.",
                "OTHER", "LOW"),

        new EvalCase("TC08",
                "Please share general information about your company.",
                "OTHER", "LOW")
    );
}