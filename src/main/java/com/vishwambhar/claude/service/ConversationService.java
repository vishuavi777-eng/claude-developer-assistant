package com.vishwambhar.claude.service;

import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.UserMessageParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationService {

    @Value("${anthropic.max-history-turns}")
    private int maxHistoryTurns;
    private final Map<String, List<MessageParam>> conversations =
            new ConcurrentHashMap<>();

    public List<MessageParam> getHistory(String sessionId) {

        return conversations.computeIfAbsent(
                sessionId,
                id -> new ArrayList<>()
        );
    }

    public void trimHistory(List<MessageParam> history) {

        synchronized (history) {

            int maxMessages = maxHistoryTurns * 2;

            while (history.size() > maxMessages) {
                history.remove(0);
                history.remove(0);
            }
        }
    }

    public void resetHistory(String sessionId) {

        List<MessageParam> history =
                conversations.get(sessionId);

        if (history != null) {
            synchronized (history) {
//                UserMessageParam d = history.get(0).asUser();
                history.clear();
            }
        }
    }

    public List<MessageParam> inspectHistory(String sessionId) {

        List<MessageParam> history =
                conversations.get(sessionId);

        if (history == null) {
            return List.of();
        }

        synchronized (history) {
            return new ArrayList<>(history);
        }
    }
}