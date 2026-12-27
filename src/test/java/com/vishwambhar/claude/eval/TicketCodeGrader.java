package com.vishwambhar.claude.eval;

import com.vishwambhar.claude.dto.TicketDtos.TicketAnalysis;

import java.util.Set;

public class TicketCodeGrader {

    private static final Set<String> CATEGORIES = Set.of(
            "TECHNICAL", "BILLING", "ESCALATION", "OTHER"
    );

    private static final Set<String> URGENCIES = Set.of(
            "LOW", "MEDIUM", "HIGH"
    );

    public static boolean passes(TicketAnalysis analysis) {

        return analysis != null
                && analysis.category != null
                && CATEGORIES.contains(analysis.category)
                && analysis.urgency != null
                && URGENCIES.contains(analysis.urgency)
                && analysis.summary != null
                && !analysis.summary.isBlank();
    }
}