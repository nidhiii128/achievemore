package com.achievemore.query.web;

import com.achievemore.query.model.TaskView;
import com.achievemore.query.model.TaskViewRepository;
import com.achievemore.query.projection.ActivityEntry;
import com.achievemore.query.projection.ActivityRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Read-only query API. Serves the projections maintained by the Kafka listener.
 * No writes happen here - that is the command service's job (CQRS separation).
 */
@RestController
@RequestMapping("/api")
public class QueryController {

    private final TaskViewRepository taskViews;
    private final ActivityRepository activity;

    public QueryController(TaskViewRepository taskViews, ActivityRepository activity) {
        this.taskViews = taskViews;
        this.activity = activity;
    }

    @GetMapping("/tasks")
    public List<TaskView> list(@RequestParam(required = false) String assignee,
                               @RequestParam(required = false) String status) {
        if (assignee != null) return taskViews.findByAssigneeOrderByUpdatedAtDesc(assignee);
        if (status != null)   return taskViews.findByStatusOrderByUpdatedAtDesc(status.toUpperCase());
        return taskViews.findAllByOrderByUpdatedAtDesc();
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<TaskView> get(@PathVariable String taskId) {
        return taskViews.findById(taskId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/activity")
    public List<ActivityEntry> feed(@RequestParam(defaultValue = "20") int limit) {
        return activity.findAllByOrderByOccurredAtDesc(PageRequest.of(0, Math.min(limit, 100)))
                .getContent();
    }
}
