package com.vishwambhar.claude.eval;

import com.anthropic.client.AnthropicClient;
import com.vishwambhar.claude.service.TicketService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@EnabledIfSystemProperty(
        named = "runLiveEvals",
        matches = "true"
)
class SummaryJudgeLiveTest {

    @Autowired
    private AnthropicClient client;

    @Autowired
    private TicketService ticketService;

    @Value("${anthropic.model}")
    private String model;

    record CalibrationCase(
            String id,
            String ticket,
            String summary,
            int humanScore
    ) {}

    @Test
    void calibrateJudge() {

        List<CalibrationCase> cases = List.of(

            new CalibrationCase(
                "CAL01",
                "Employee service returns HTTP 500 for all users.",
                "All users receive HTTP 500 errors from employee service.",
                2
            ),

            new CalibrationCase(
                "CAL02",
                "My payment of 500 rupees was deducted twice.",
                "The customer reported a duplicate charge.",
                1
            ),

            new CalibrationCase(
                "CAL03",
                "Task service is responding slowly.",
                "Task service is offline due to a database failure.",
                0
            ),

            new CalibrationCase(
                "CAL04",
                "Employee API timed out intermittently for five minutes.",
                "Employee API timed out for five minutes due to a database outage.",
                0
            )
        );

        SummaryJudge judge = new SummaryJudge(client, model);

        int matches = 0;

        for (CalibrationCase test : cases) {

            SummaryJudge.JudgeResult result =
                    judge.judge(test.ticket(), test.summary());

            if (result.score == test.humanScore()) {
                matches++;
            }

            System.out.printf(
                    "%s | Human: %d | Judge: %d | %s%n",
                    test.id(),
                    test.humanScore(),
                    result.score,
                    result.explanation
            );
        }

        double agreement =
                matches * 100.0 / cases.size();

        System.out.println("Agreement: " + agreement + "%");

        assertTrue(
                agreement >= 75.0,
                "Judge calibration failed"
        );
    }

    @Test
    void evaluateGeneratedSummary() {

        String ticket =
                "Employee creation fails because the email "
                + "already exists in the employee database.";

        var response = ticketService.analyzeTicket(ticket);

        SummaryJudge judge = new SummaryJudge(client, model);

        var result = judge.judge(
                ticket,
                response.analysis().summary
        );

        System.out.println("Summary: " + response.analysis().summary);
        System.out.println("Strengths: " + result.strengths);
        System.out.println("Weaknesses: " + result.weaknesses);
        System.out.println("Explanation: " + result.explanation);
        System.out.println("Score: " + result.score + "/2");

        assertEquals(2, result.score.intValue());
    }
}