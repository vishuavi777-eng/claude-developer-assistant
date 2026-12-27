package com.vishwambhar.claude.controller;

import com.anthropic.client.AnthropicClient;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        properties = "spring.ai.mcp.server.enabled=false"
)
@AutoConfigureMockMvc
class ApplicationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnthropicClient client;

    @Test
    void shouldRejectInvalidTicket() throws Exception {

        mockMvc.perform(
                post("/api/claude/tickets/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"ticket": ""}
                        """)
        )
        .andExpect(status().isBadRequest())
        .andExpect(header().exists("X-Trace-Id"));

        verifyNoInteractions(client);
    }

    @Test
    void shouldRetrieveEmployeeRunbook() throws Exception {

        mockMvc.perform(
                post("/api/claude/knowledge/retrieve")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                          "prompt": "How do I investigate duplicate employee email?"
                        }
                        """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].source")
                .value("## EMPLOYEE-RUNBOOK"));

        verifyNoInteractions(client);
    }

    @Test
    void shouldAvoidModelCallWhenKnowledgeIsMissing()
            throws Exception {

        mockMvc.perform(
                post("/api/claude/knowledge/rag")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                          "prompt": "Who won the FIFA World Cup in 2018?"
                        }
                        """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.apiCalls").value(0))
        .andExpect(jsonPath("$.answer")
                .value("No relevant knowledge found."));

        verifyNoInteractions(client);
    }
}