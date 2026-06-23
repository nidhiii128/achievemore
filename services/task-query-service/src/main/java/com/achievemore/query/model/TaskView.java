package com.achievemore.query.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Denormalized read model: the current state of a task, ready to serve. */
@Entity
@Table(name = "task_view")
public class TaskView {

    @Id
    private String taskId;

    private String title;
    @Column(length = 2000)
    private String description;
    private String status;
    private String assignee;
    private String createdBy;
    private Instant createdAt;
    private Instant updatedAt;

    protected TaskView() { }

    public TaskView(String taskId) { this.taskId = taskId; }

    public String getTaskId() { return taskId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getAssignee() { return assignee; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setTitle(String v) { this.title = v; }
    public void setDescription(String v) { this.description = v; }
    public void setStatus(String v) { this.status = v; }
    public void setAssignee(String v) { this.assignee = v; }
    public void setCreatedBy(String v) { this.createdBy = v; }
    public void setCreatedAt(Instant v) { this.createdAt = v; }
    public void setUpdatedAt(Instant v) { this.updatedAt = v; }
}
