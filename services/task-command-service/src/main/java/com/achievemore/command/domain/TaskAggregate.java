package com.achievemore.command.domain;

import com.achievemore.command.event.*;
import com.achievemore.command.store.StoredEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

/**
 * In-memory task state rebuilt by folding its event history. The command side
 * replays events to decide whether a new command is valid (e.g. you cannot
 * complete a task that is already completed), then emits a new event.
 */
public class TaskAggregate {

    private String taskId;
    private TaskStatus status;
    private String assignee;
    private boolean exists;
    private long version;

    private TaskAggregate() { }

    /** Rebuild current state from the stored event stream. */
    public static TaskAggregate replay(List<StoredEvent> history, ObjectMapper mapper) {
        TaskAggregate agg = new TaskAggregate();
        for (StoredEvent row : history) {
            agg.apply(deserialize(row, mapper));
            agg.version = row.getSequenceNo();
        }
        return agg;
    }

    private static TaskEvent deserialize(StoredEvent row, ObjectMapper mapper) {
        try {
            Class<? extends TaskEvent> clazz = switch (row.getEventType()) {
                case "TaskCreated"   -> TaskCreated.class;
                case "TaskAssigned"  -> TaskAssigned.class;
                case "TaskCompleted" -> TaskCompleted.class;
                default -> throw new IllegalStateException("Unknown event: " + row.getEventType());
            };
            return mapper.readValue(row.getPayload(), clazz);
        } catch (Exception e) {
            throw new IllegalStateException("Could not replay event " + row.getId(), e);
        }
    }

    private void apply(TaskEvent event) {
        if (event instanceof TaskCreated c) {
            this.taskId = c.taskId();
            this.status = TaskStatus.OPEN;
            this.exists = true;
        } else if (event instanceof TaskAssigned a) {
            this.assignee = a.assignee();
            this.status = TaskStatus.IN_PROGRESS;
        } else if (event instanceof TaskCompleted) {
            this.status = TaskStatus.COMPLETED;
        }
    }

    public boolean exists()        { return exists; }
    public TaskStatus status()     { return status; }
    public String assignee()       { return assignee; }
    public long version()          { return version; }
}
