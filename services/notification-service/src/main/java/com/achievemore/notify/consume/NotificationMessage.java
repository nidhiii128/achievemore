package com.achievemore.notify.consume;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/** Subset of the task event we care about for notifications. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NotificationMessage(
        String eventType,
        String taskId,
        String title,
        String assignee,
        String completedBy,
        Instant occurredAt
) {
    /** Build a short, human-friendly notification line. */
    public String toHeadline() {
        return switch (eventType == null ? "" : eventType) {
            case "TaskCreated"   -> "New task created: " + title;
            case "TaskAssigned"  -> "Task assigned to " + assignee;
            case "TaskCompleted" -> "Task completed by " + completedBy;
            default -> "Task updated";
        };
    }
}
