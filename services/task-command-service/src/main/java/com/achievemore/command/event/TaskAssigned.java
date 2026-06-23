package com.achievemore.command.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskAssigned(
        String taskId,
        String assignee,
        Instant occurredAt
) implements TaskEvent {}
