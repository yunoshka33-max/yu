package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import java.time.LocalDate;
import jakarta.validation.constraints.*;

public record TaskDto(
        @NotBlank(message = "Заполните поле") @Size(max = 120) String title,
        @NotBlank(message = "Заполните поле") @Size(max = 500) String description,
        @NotNull(message = "Обязательное поле") Priority priority,
        @NotNull(message = "Обязательное поле") LocalDate dueDate
) {}
