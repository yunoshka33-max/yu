package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import jakarta.validation.constraints.*;

public record TaskAssignmentDto(
        @NotNull(message = "Обязательное поле") @Positive Long taskId,
        @NotNull(message = "Обязательное поле") @Positive Long userId
) {}
