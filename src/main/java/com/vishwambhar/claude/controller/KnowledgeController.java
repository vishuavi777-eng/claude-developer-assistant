package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.security.AiGuardrails;
import com.vishwambhar.claude.service.KnowledgeService;
import com.vishwambhar.claude.service.KnowledgeService.KnowledgeResponse;
import com.vishwambhar.claude.service.RunbookRetriever;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/claude/knowledge")
public class KnowledgeController {

    private final KnowledgeService service;

    public KnowledgeController(KnowledgeService service) {
        this.service = service;
    }

    @PostMapping("/cache")
    public KnowledgeResponse cache(@RequestBody Request request) {
        return service.cachedAsk(validate(request));
    }

    private String validate(Request request) {
        if (request == null || request.prompt() == null
                || request.prompt().isBlank()
                || request.prompt().length() > 1000) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Invalid prompt"
            );
        }

        return AiGuardrails.requirePrompt(
                request.prompt(),
                1000
        );
    }

    public record Request(String prompt) {}


    @PostMapping("/retrieve")
    public List<RunbookRetriever.SearchResult> retrieve(@RequestBody Request request) {
        return service.retrieve(validate(request));
    }

    @PostMapping("/rag")
    public KnowledgeResponse rag(@RequestBody Request request) {
        return service.ragAsk(validate(request));
    }
}