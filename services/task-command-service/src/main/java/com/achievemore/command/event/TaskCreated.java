package com.achievemore.command.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskCreated(
        String taskId,
        String title,
        String description,
        String createdBy,
        Instant occurredAt
) implements TaskEvent {}
