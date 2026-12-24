package com.vishwambhar.claude.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AgentExecutorConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService agentToolExecutor() {

        return Executors.newFixedThreadPool(4);
    }
}