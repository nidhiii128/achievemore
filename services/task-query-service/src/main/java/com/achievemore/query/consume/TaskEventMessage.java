package com.achievemore.query.consume;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/**
 * Wire format of a task event as received from Kafka. Deliberately permissive:
 * one flat record carries the union of fields across all event types, with the
 * "eventType" discriminator telling us which fields are meaningful.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskEventMessage(
        String eventType,
        String taskId,
        String title,
        String description,
        String createdBy,
        String assignee,
        String completedBy,
        Instant occurredAt
) {}
