package com.vishwambhar.claude.service;

import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TicketMetricsTest {

    @Test
    void shouldRecordProductionMetrics() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        TicketMetrics metrics = new TicketMetrics(registry);
        String model = "claude-haiku-5-5";

        metrics.recordUsage(model, 700, 50, 0, 0);

        metrics.recordDuration(
                model, true,
                TimeUnit.MILLISECONDS.toNanos(1000));

        metrics.recordDuration(
                model, false,
                TimeUnit.MILLISECONDS.toNanos(2000));

        Timer timer = registry.get("ai.ticket.duration")
                .tag("model", model)
                .timer();

        assertEquals(2L, timer.count());

        assertEquals(1500.0,
                timer.mean(TimeUnit.MILLISECONDS), 0.01);

        assertEquals(1.0,
                registry.get("ai.ticket.errors")
                        .tag("model", model)
                        .counter().count());

        assertEquals(700.0,
                registry.get("ai.ticket.tokens")
                        .tags("model", model, "kind", "input")
                        .counter().count());

        assertEquals(0.000095,
                registry.get("ai.ticket.cost.usd")
                        .tag("model", model)
                        .counter().count(),
                0.000000001);
    }
}