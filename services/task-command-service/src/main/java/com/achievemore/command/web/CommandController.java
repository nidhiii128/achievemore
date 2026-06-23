package com.achievemore.command.web;

import com.achievemore.command.domain.TaskCommandService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST surface for issuing commands. Commands return 202 Accepted: the write is
 * durable in the event store, while read models update asynchronously via Kafka.
 */
@RestController
@RequestMapping("/api/tasks")
public class CommandController {

    private final TaskCommandService service;

    public CommandController(TaskCommandService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TaskAcceptedResponse> create(@Valid @RequestBody CreateTaskRequest req) {
        String taskId = service.createTask(req.title(), req.description(), req.createdBy());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new TaskAcceptedResponse(taskId, "OPEN"));
    }

    @PostMapping("/{taskId}/assign")
    public ResponseEntity<TaskAcceptedResponse> assign(@PathVariable String taskId,
                                                       @Valid @RequestBody AssignTaskRequest req) {
        service.assignTask(taskId, req.assignee());
        return ResponseEntity.accepted().body(new TaskAcceptedResponse(taskId, "IN_PROGRESS"));
    }

    @PostMapping("/{taskId}/complete")
    public ResponseEntity<TaskAcceptedResponse> complete(@PathVariable String taskId,
                                                         @Valid @RequestBody CompleteTaskRequest req) {
        service.completeTask(taskId, req.completedBy());
        return ResponseEntity.accepted().body(new TaskAcceptedResponse(taskId, "COMPLETED"));
    }
}
