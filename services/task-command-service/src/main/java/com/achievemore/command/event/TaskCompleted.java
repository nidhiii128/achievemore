package com.achievemore.command.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskCompleted(
        String taskId,
        String completedBy,
        Instant occurredAt
) implements TaskEvent {}
