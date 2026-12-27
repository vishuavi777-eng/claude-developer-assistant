package com.vishwambhar.claude.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class TicketTraceFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(TicketTraceFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        return !request.getRequestURI().equals(
                request.getContextPath()
                        + "/api/claude/tickets/analyze"
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String traceId = UUID.randomUUID().toString();

        MDC.put("ticketTraceId", traceId);

        long start = System.nanoTime();

        response.setHeader("X-Trace-Id", traceId);

        try {

            log.info("traceId={} stage=request.started", traceId);

            filterChain.doFilter(request, response);

            log.info(
                    "traceId={} stage=request.completed status={} durationMs={}",
                    traceId,
                    response.getStatus(),
                    (System.nanoTime() - start) / 1_000_000
            );

        } catch (ServletException | IOException | RuntimeException e) {

            log.warn(
                    "traceId={} stage=request.failed error={}",
                    traceId,
                    e.getClass().getSimpleName()
            );

            throw e;

        } finally {

            MDC.remove("ticketTraceId");
        }
    }
}