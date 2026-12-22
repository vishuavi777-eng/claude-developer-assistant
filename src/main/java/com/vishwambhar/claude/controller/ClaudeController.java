package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.dto.ChatRequest;
import com.vishwambhar.claude.dto.ChatResponse;
import com.vishwambhar.claude.service.ClaudeService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claude")
public class ClaudeController {

    private final ClaudeService claudeService;

    public ClaudeController(ClaudeService claudeService) {
        this.claudeService = claudeService;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return claudeService.chat(request.prompt());
    }
}