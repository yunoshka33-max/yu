package com.tasks.taskservice.model;

import java.time.Instant;

public class TaskAssignment {
    private Long id;
    private Long taskId;
    private Long userId;
    private Instant assignedAt;
    private TaskStatus status;

    public TaskAssignment(Long id,
            Long taskId, Long userId, Instant assignedAt, TaskStatus status) {
        this.id = id;
        this.taskId = taskId;
        this.userId = userId;
        this.assignedAt = assignedAt;
        this.status = status;
    }

    public Long getId() { return id; }
    public Long getTaskId() { return taskId; }
    public Long getUserId() { return userId; }
    public Instant getAssignedAt() { return assignedAt; }
    public TaskStatus getStatus() { return status; }

    public void setId(Long id) { this.id = id; }

    public TaskAssignment withStatus(TaskStatus next) {
        return new TaskAssignment(id, taskId, userId, assignedAt, next);
    }
}
