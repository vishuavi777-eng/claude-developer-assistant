package com.vishwambhar.claude.service;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class TicketMetrics {

    private final MeterRegistry registry;

    private record Price(double input, double output) {}

    private static final Map<String, Price> PRICES = Map.of(
        "claude-haiku-5-5", new Price(0.10, 0.50),
        "claude-sonnet-5-6", new Price(2.00, 10.00),
        "claude-sonnet-4-6", new Price(3.00, 15.00)
    );

    public TicketMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    private String modelTag(String model) {
        return PRICES.containsKey(model) ? model : "unknown";
    }

    public void recordDuration(
            String model, boolean success, long nanos) {

        String tag = modelTag(model);

        Timer timer = Timer.builder("ai.ticket.duration")
                .tag("model", tag)
                .publishPercentiles(0.95)
                .register(registry);

        timer.record(nanos, TimeUnit.NANOSECONDS);

        Counter errors = registry.counter(
                "ai.ticket.errors", "model", tag);

        if (!success) {
            errors.increment();
        }

        Gauge.builder("ai.ticket.duration.p95", timer,
                t -> {
                    var values = t.takeSnapshot().percentileValues();
                    return values.length == 0
                            ? Double.NaN
                            : values[0].value(TimeUnit.SECONDS);
                })
                .tag("model", tag)
                .baseUnit("seconds")
                .register(registry);
    }

    public void recordUsage(
            String model,
            long inputTokens,
            long outputTokens,
            long cacheWriteTokens,
            long cacheReadTokens) {

        String tag = modelTag(model);

        recordTokens(tag, "input", inputTokens);
        recordTokens(tag, "output", outputTokens);
        recordTokens(tag, "cache_write", cacheWriteTokens);
        recordTokens(tag, "cache_read", cacheReadTokens);

        registry.counter(
                "ai.ticket.usage.responses", "model", tag)
                .increment();

        Price price = PRICES.get(model);

        // This cost estimator covers uncached requests only.
        if (price == null
                || cacheWriteTokens > 0
                || cacheReadTokens > 0) {

            registry.counter(
                    "ai.ticket.cost.unpriced", "model", tag)
                    .increment();
            return;
        }

        if ("claude-haiku-5-5".equals(model)
                && inputTokens > 100_000) {
            price = new Price(0.50, 2.50);
        }

        double cost = (
                inputTokens * price.input()
                + outputTokens * price.output()
        ) / 1_000_000.0;

        registry.counter(
                "ai.ticket.cost.usd", "model", tag)
                .increment(cost);
    }

    private void recordTokens(
            String model, String kind, long count) {

        registry.counter("ai.ticket.tokens",
                "model", model,
                "kind", kind)
                .increment(count);
    }
}