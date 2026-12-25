package com.vishwambhar.claude.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class RunbookRetriever {

    private final List<Chunk> index;

    private static final Set<String> STOP_WORDS = Set.of(
        "a", "an", "the", "is", "are", "of", "to",
        "for", "and", "in", "what", "how", "should",
        "i", "do", "my", "with", "can", "me", "using"
    );

    public RunbookRetriever() throws IOException {

        String document;

        try (var input = new ClassPathResource(
                "knowledge/developer-runbook.md")
                .getInputStream()) {

            document = new String(
                input.readAllBytes(),
                StandardCharsets.UTF_8
            );
        }

        index = Arrays.stream(document.split("(?m)^---\\h*$"))
            .map(String::strip)
            .filter(text -> !text.isBlank())
            .map(text -> new Chunk(
                text.lines().findFirst().orElse("unknown"),
                text,
                vectorize(text)
            ))
            .toList();
    }

    private Set<String> vectorize(String text) {

        return Arrays.stream(
                text.toLowerCase(Locale.ROOT)
                    .split("[^a-z0-9-]+")
            )
            .filter(word -> !word.isBlank())
            .filter(word -> !STOP_WORDS.contains(word))
            .collect(Collectors.toSet());
    }

    private double similarity(Set<String> a, Set<String> b) {

        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }

        long common = a.stream()
            .filter(b::contains)
            .count();

        return common / Math.sqrt(
            (double) a.size() * b.size()
        );
    }

    public List<SearchResult> search(String question) {

        Set<String> queryVector = vectorize(question);

        return index.stream()
            .map(chunk -> new SearchResult(
                chunk.source(),
                chunk.text(),
                similarity(queryVector, chunk.vector())
            ))
            .filter(result -> result.score() >= 0.12)
            .sorted(
                Comparator.comparingDouble(SearchResult::score)
                    .reversed()
            )
            .limit(2)
            .toList();
    }

    private record Chunk(
        String source,
        String text,
        Set<String> vector
    ) {}

    public record SearchResult(
        String source,
        String text,
        double score
    ) {}
}