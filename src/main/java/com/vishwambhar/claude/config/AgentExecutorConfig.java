package com.vishwambhar.claude.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;

@Configuration
public class AgentExecutorConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService agentToolExecutor() {

        return Executors.newFixedThreadPool(4);
    }

    @Bean(destroyMethod = "shutdown")
    public ExecutorService agentWorkerExecutor() {

        return new ThreadPoolExecutor(
                2,
                2,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(8),
                new ThreadPoolExecutor.AbortPolicy()
        );
    }
}