package com.vishwambhar.claude.eval;

import com.vishwambhar.claude.dto.TicketDtos;
import com.vishwambhar.claude.service.TicketService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;
import static com.vishwambhar.claude.eval.TicketEvalRunner.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@EnabledIfSystemProperty(
        named = "runLiveEvals",
        matches = "true"
)
class TicketLiveEvalTest {

    @Autowired
    private TicketService ticketService;

    @Value("${anthropic.model}")
    private String model;

    @Test
    void evaluateTicketClassifier() {

        System.out.println("Configured model: " + model);

        TicketEvalRunner runner = new TicketEvalRunner();

        EvalReport report = runner.run(
                TicketGoldenDataset.CASES,
                this::classify
        );

        assertTrue(
                report.passesGate(),
                "Ticket classifier failed the quality gate"
        );
    }

    private Prediction classify(String input) {
        TicketDtos.TicketResponse ticketResponse = this.ticketService.analyzeTicket(input);
        return new Prediction(
                ticketResponse.analysis().category,
                ticketResponse.analysis().urgency
        );
    }
}