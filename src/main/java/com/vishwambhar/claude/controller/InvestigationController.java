package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.service.IncidentOrchestrator;
import com.vishwambhar.claude.service.IncidentOrchestrator.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claude/agent")
public class InvestigationController {

    private final IncidentOrchestrator orchestrator;

    public InvestigationController(
            IncidentOrchestrator orchestrator) {

        this.orchestrator = orchestrator;
    }

    @PostMapping("/investigate")
    public InvestigationReport investigate(
            @RequestBody InvestigationRequest request) {

        return orchestrator.investigate(request);
    }
}