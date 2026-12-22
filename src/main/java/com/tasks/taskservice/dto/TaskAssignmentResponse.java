package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import java.time.Instant;

public record TaskAssignmentResponse(
        Long id, Long taskId, Long userId, Instant assignedAt, TaskStatus status) {
    public static TaskAssignmentResponse from(TaskAssignment item) {
        return new TaskAssignmentResponse(
                item.getId(),
                item.getTaskId(),
                item.getUserId(),
                item.getAssignedAt(),
                item.getStatus());
    }
}
