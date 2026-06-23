package com.achievemore.query.consume;

import com.achievemore.query.model.TaskView;
import com.achievemore.query.model.TaskViewRepository;
import com.achievemore.query.projection.ActivityEntry;
import com.achievemore.query.projection.ActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Consumes task events and updates both projections in one transaction. This is
 * the only place the read models are written - keeping them eventually
 * consistent with the event store on the command side.
 */
@Component
public class TaskEventListener {

    private static final Logger log = LoggerFactory.getLogger(TaskEventListener.class);

    private final TaskViewRepository taskViews;
    private final ActivityRepository activity;

    public TaskEventListener(TaskViewRepository taskViews, ActivityRepository activity) {
        this.taskViews = taskViews;
        this.activity = activity;
    }

    @KafkaListener(topics = "task-events", groupId = "task-query-service")
    @Transactional
    public void on(TaskEventMessage event) {
        log.info("Projecting {} for task {}", event.eventType(), event.taskId());
        switch (event.eventType()) {
            case "TaskCreated"   -> onCreated(event);
            case "TaskAssigned"  -> onAssigned(event);
            case "TaskCompleted" -> onCompleted(event);
            default -> log.warn("Ignoring unknown event type {}", event.eventType());
        }
    }

    private void onCreated(TaskEventMessage e) {
        TaskView view = new TaskView(e.taskId());
        view.setTitle(e.title());
        view.setDescription(e.description());
        view.setStatus("OPEN");
        view.setCreatedBy(e.createdBy());
        view.setCreatedAt(e.occurredAt());
        view.setUpdatedAt(e.occurredAt());
        taskViews.save(view);
        record(e, "%s created task \"%s\"".formatted(e.createdBy(), e.title()));
    }

    private void onAssigned(TaskEventMessage e) {
        taskViews.findById(e.taskId()).ifPresent(view -> {
            view.setAssignee(e.assignee());
            view.setStatus("IN_PROGRESS");
            view.setUpdatedAt(e.occurredAt());
            taskViews.save(view);
        });
        record(e, "Task assigned to %s".formatted(e.assignee()));
    }

    private void onCompleted(TaskEventMessage e) {
        taskViews.findById(e.taskId()).ifPresent(view -> {
            view.setStatus("COMPLETED");
            view.setUpdatedAt(e.occurredAt());
            taskViews.save(view);
        });
        record(e, "%s completed the task".formatted(e.completedBy()));
    }

    private void record(TaskEventMessage e, String message) {
        Instant when = e.occurredAt() != null ? e.occurredAt() : Instant.now();
        activity.save(new ActivityEntry(e.taskId(), e.eventType(), message, when));
    }
}
