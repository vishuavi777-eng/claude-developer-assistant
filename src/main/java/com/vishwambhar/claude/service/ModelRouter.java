package com.vishwambhar.claude.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ModelRouter {

    public enum Workload {
        STANDARD,
        PRIORITY
    }

    private final String standardModel;
    private final String priorityModel;

    public ModelRouter(
            @Value("${anthropic.routing.standard-model}")
            String standardModel,

            @Value("${anthropic.routing.priority-model}")
            String priorityModel,

            @Value("${anthropic.allowed-models}")
            List<String> allowedModels
    ) {

        if (!allowedModels.contains(standardModel)
                || !allowedModels.contains(priorityModel)) {

            throw new IllegalArgumentException(
                    "Routing configuration contains unsupported models"
            );
        }

        this.standardModel = standardModel;
        this.priorityModel = priorityModel;
    }

    public String route(Workload workload) {

        return switch (workload) {
            case STANDARD -> standardModel;
            case PRIORITY -> priorityModel;
        };
    }
}