package com.achievemore.command.web;

import jakarta.validation.constraints.NotBlank;

public record CompleteTaskRequest(
        @NotBlank(message = "completedBy is required")
        String completedBy
) {}
