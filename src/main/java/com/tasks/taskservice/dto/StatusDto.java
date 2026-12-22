package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record StatusDto(@NotNull(message = "Укажите статус") TaskStatus status) {}
