package com.vishwambhar.claude.security;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AgentAuditTest {

    @Test
    void shouldAuditDeniedToolWithoutLoggingUntrustedName() {

        Logger logger =
                (Logger) LoggerFactory.getLogger("AI_AUDIT");

        ListAppender<ILoggingEvent> appender =
                new ListAppender<>();

        appender.start();
        logger.addAppender(appender);

        try {

            UUID runId = UUID.randomUUID();
            UUID actionId = UUID.randomUUID();

            AgentAudit.permission(
                    runId,
                    actionId,
                    "unknown-tool\nFAKE_SECRET",
                    false
            );

            String message = appender.list.get(0)
                    .getFormattedMessage();

            assertTrue(message.contains("decision=DENIED"));
            assertTrue(message.contains("tool=UNKNOWN"));
            assertTrue(message.contains(runId.toString()));
            assertTrue(message.contains(actionId.toString()));

            assertFalse(message.contains("FAKE_SECRET"));

        } finally {

            logger.detachAppender(appender);
            appender.stop();
        }
    }
}