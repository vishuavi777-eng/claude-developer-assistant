package com.vishwambhar.claude.dto;

public class TicketDtos {

    public record TicketRequest(
            String ticket
    ) {}

    public static class TicketAnalysis {

        public String category;
        public String urgency;
        public String summary;
    }

    public record TicketResponse(
            TicketAnalysis analysis,
            String stopReason,
            long inputTokens,
            long outputTokens
    ) {}
}