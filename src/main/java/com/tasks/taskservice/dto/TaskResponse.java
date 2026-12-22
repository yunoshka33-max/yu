package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import java.time.LocalDate;

public record TaskResponse(
        Long id, Long projectId, String title, String description, Priority priority, LocalDate dueDate, TaskStatus status) {
    public static TaskResponse from(Task item) {
        return new TaskResponse(
                item.getId(),
                item.getProjectId(),
                item.getTitle(),
                item.getDescription(),
                item.getPriority(),
                item.getDueDate(),
                item.getStatus());
    }
}
