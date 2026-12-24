package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.dto.TicketDtos.*;
import com.vishwambhar.claude.service.TicketService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claude/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping("/analyze")
    public TicketResponse analyze(
            @RequestBody TicketRequest request
    ) {

        return ticketService.analyzeTicket(request.ticket());
    }
}