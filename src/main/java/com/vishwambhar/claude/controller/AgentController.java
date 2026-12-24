package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.dto.AgentDtos.*;
import com.vishwambhar.claude.service.AgentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/claude/agent")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/preview")
    public AgentPreviewResponse preview(
            @RequestBody AgentRequest request) {

        return agentService.inspect(request);
    }

    @PostMapping("/run")
    public AgentRunResponse run(
            @RequestBody AgentRequest request) {

        return agentService.run(request);
    }

    @PostMapping("/sessions/{sessionId}/run")
    public AgentRunResponse runSession(
            @PathVariable String sessionId,
            @RequestBody AgentRequest request) {

        return agentService.runSession(sessionId, request);
    }

    @GetMapping("/sessions/{sessionId}/stats")
    public Map<String, Integer> sessionStats(
            @PathVariable String sessionId) {

        return agentService.sessionStats(sessionId);
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearSession(
            @PathVariable String sessionId) {

        agentService.clearSession(sessionId);
    }
}