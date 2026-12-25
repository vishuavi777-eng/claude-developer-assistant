package com.vishwambhar.claude.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Configuration
@Profile("mcp")
public class McpSecurityConfig {

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter>
            mcpAuthenticationFilter(
                @Value("${DEVELOPER_MCP_API_KEY:}")
                String apiKey) {

        if (apiKey.isBlank()) {
            throw new IllegalStateException(
                "MCP API key is not configured"
            );
        }

        OncePerRequestFilter filter =
            new OncePerRequestFilter() {

                @Override
                protected void doFilterInternal(
                        HttpServletRequest request,
                        HttpServletResponse response,
                        FilterChain filterChain)
                        throws ServletException, IOException {

                    String receivedKey =
                        request.getHeader("X-MCP-API-Key");

                    boolean authenticated =
                        receivedKey != null
                        && MessageDigest.isEqual(
                            apiKey.getBytes(StandardCharsets.UTF_8),
                            receivedKey.getBytes(StandardCharsets.UTF_8)
                        );

                    if (!authenticated) {
                        response.setHeader(
                            "WWW-Authenticate",
                            "ApiKey realm=\"developer-assistant\""
                        );
                        response.setStatus(
                            HttpServletResponse.SC_UNAUTHORIZED
                        );
                        return;
                    }

                    filterChain.doFilter(request, response);
                }
            };

        FilterRegistrationBean<OncePerRequestFilter>
            registration = new FilterRegistrationBean<>(filter);

        registration.addUrlPatterns("/mcp", "/mcp/*");
        registration.setAsyncSupported(true);

        return registration;
    }
}