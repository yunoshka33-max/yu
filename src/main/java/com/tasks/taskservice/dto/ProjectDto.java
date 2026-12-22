package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import java.time.LocalDate;
import jakarta.validation.constraints.*;

public record ProjectDto(
        @NotBlank(message = "Заполните поле") @Size(max = 100) String name,
        @NotBlank(message = "Заполните поле") @Size(max = 500) String description,
        @NotNull(message = "Обязательное поле") LocalDate startDate,
        @NotNull(message = "Обязательное поле") LocalDate endDate,
        @NotNull(message = "Обязательное поле") ProjectStatus status
) {}
