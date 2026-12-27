package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.dto.TicketDtos.*;
import com.vishwambhar.claude.service.ModelRouter;
import com.vishwambhar.claude.service.TicketService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claude/tickets")
public class TicketController {

    private final TicketService ticketService;

    private final ModelRouter modelRouter;

    public TicketController(
            TicketService ticketService,
            ModelRouter modelRouter
    ) {
        this.ticketService = ticketService;
        this.modelRouter = modelRouter;
    }

    @PostMapping("/analyze")
    public TicketResponse analyze(
            @RequestBody TicketRequest request,
            @RequestParam(
                    name = "workload",
                    defaultValue = "STANDARD"
            ) ModelRouter.Workload workload
    ) {

        String selectedModel = modelRouter.route(workload);

        return ticketService.analyzeTicket(
                request.ticket(),
                selectedModel
        );
    }
}