package com.achievemore.query.projection;

import jakarta.persistence.*;

import java.time.Instant;

/** One human-readable line in the live activity feed. */
@Entity
@Table(name = "activity_feed")
public class ActivityEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String taskId;
    private String eventType;
    private String message;
    private Instant occurredAt;

    protected ActivityEntry() { }

    public ActivityEntry(String taskId, String eventType, String message, Instant occurredAt) {
        this.taskId = taskId;
        this.eventType = eventType;
        this.message = message;
        this.occurredAt = occurredAt;
    }

    public Long getId() { return id; }
    public String getTaskId() { return taskId; }
    public String getEventType() { return eventType; }
    public String getMessage() { return message; }
    public Instant getOccurredAt() { return occurredAt; }
}
