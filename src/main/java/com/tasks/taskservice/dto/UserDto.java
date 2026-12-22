package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;
import jakarta.validation.constraints.*;

public record UserDto(
        @NotBlank(message = "Заполните поле") @Size(max = 100) String name,
        @NotBlank(message = "Заполните поле") @Size(max = 200) @Email(message = "Некорректная почта") String email,
        @NotNull(message = "Обязательное поле") Role role
) {}
