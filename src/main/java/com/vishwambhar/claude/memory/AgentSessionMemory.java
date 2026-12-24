package com.vishwambhar.claude.memory;

import com.anthropic.models.messages.MessageParam;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AgentSessionMemory {

    private final Map<String, Session> sessions =
            new ConcurrentHashMap<>();

    public Session getOrCreate(String sessionId) {

        return sessions.computeIfAbsent(
                sessionId,
                id -> new Session()
        );
    }

    public void clear(String sessionId) {

        Session session = sessions.get(sessionId);

        if (session != null) {
            session.clear();
        }
    }

    public Map<String, Integer> stats(String sessionId) {

        Session session = sessions.get(sessionId);

        if (session == null) {
            return Map.of(
                    "storedTurns", 0,
                    "storedMessages", 0
            );
        }

        return session.stats();
    }

    public static class Session {

        private static final int MAX_TURNS = 3;

        private final Deque<List<MessageParam>> turns =
                new ArrayDeque<>();

        public synchronized List<MessageParam> snapshot() {

            List<MessageParam> history = new ArrayList<>();

            for (List<MessageParam> turn : turns) {
                history.addAll(turn);
            }

            return List.copyOf(history);
        }

        public synchronized void remember(
                List<MessageParam> completedTurn) {

            turns.addLast(List.copyOf(completedTurn));

            while (turns.size() > MAX_TURNS) {
                turns.removeFirst();
            }
        }

        public synchronized void clear() {
            turns.clear();
        }

        public synchronized Map<String, Integer> stats() {

            int messageCount = turns.stream()
                    .mapToInt(List::size)
                    .sum();

            return Map.of(
                    "storedTurns", turns.size(),
                    "storedMessages", messageCount
            );
        }
    }
}