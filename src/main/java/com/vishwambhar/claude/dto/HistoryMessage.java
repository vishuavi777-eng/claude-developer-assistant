package com.vishwambhar.claude.dto;

public record HistoryMessage(
        String role,
        String content
) {
}