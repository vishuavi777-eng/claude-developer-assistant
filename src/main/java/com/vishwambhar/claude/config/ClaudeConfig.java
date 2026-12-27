package com.vishwambhar.claude.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class ClaudeConfig {
    @Bean
    public AnthropicClient anthropicClient(@Value("${anthropic.max-retries:2}") int maxRetries) {

        return AnthropicOkHttpClient.builder()
                .fromEnv()
                .maxRetries(maxRetries)
                .build();
    }

    @Bean
    public ThreadPoolTaskExecutor streamingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(10);
        executor.setThreadNamePrefix("claude-stream-");
        return executor;
    }
}
