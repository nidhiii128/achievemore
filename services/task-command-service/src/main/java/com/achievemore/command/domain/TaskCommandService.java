package com.achievemore.command.domain;

import com.achievemore.command.event.*;
import com.achievemore.command.store.EventStore;
import com.achievemore.command.store.StoredEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service for the write side. Each method loads the aggregate's
 * history, enforces business rules, then appends exactly one new event.
 */
@Service
public class TaskCommandService {

    private final EventStore eventStore;
    private final ObjectMapper objectMapper;

    public TaskCommandService(EventStore eventStore, ObjectMapper objectMapper) {
        this.eventStore = eventStore;
        this.objectMapper = objectMapper;
    }

    public String createTask(String title, String description, String createdBy) {
        String taskId = UUID.randomUUID().toString();
        TaskCreated event = new TaskCreated(taskId, title, description, createdBy, Instant.now());
        eventStore.append(taskId, 0, event);   // version 0 => brand new aggregate
        return taskId;
    }

    public void assignTask(String taskId, String assignee) {
        TaskAggregate agg = loadOrThrow(taskId);
        if (agg.status() == TaskStatus.COMPLETED) {
            throw new DomainException("Cannot assign a task that is already completed.");
        }
        eventStore.append(taskId, agg.version(), new TaskAssigned(taskId, assignee, Instant.now()));
    }

    public void completeTask(String taskId, String completedBy) {
        TaskAggregate agg = loadOrThrow(taskId);
        if (agg.status() == TaskStatus.COMPLETED) {
            throw new DomainException("Task is already completed.");
        }
        eventStore.append(taskId, agg.version(), new TaskCompleted(taskId, completedBy, Instant.now()));
    }

    private TaskAggregate loadOrThrow(String taskId) {
        List<StoredEvent> history = eventStore.load(taskId);
        TaskAggregate agg = TaskAggregate.replay(history, objectMapper);
        if (!agg.exists()) {
            throw new DomainException("Task " + taskId + " does not exist.");
        }
        return agg;
    }
}
