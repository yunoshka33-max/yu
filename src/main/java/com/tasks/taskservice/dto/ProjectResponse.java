package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import java.time.LocalDate;

public record ProjectResponse(
        Long id, String name, String description, LocalDate startDate, LocalDate endDate, ProjectStatus status) {
    public static ProjectResponse from(Project item) {
        return new ProjectResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getStartDate(),
                item.getEndDate(),
                item.getStatus());
    }
}
