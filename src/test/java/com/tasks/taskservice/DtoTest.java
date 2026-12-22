package com.tasks.taskservice;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.model.*;
import jakarta.validation.Validation;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DtoTest {
    @Test
    void badUserAndAssignment() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertEquals(3, validator.validate(new UserDto(" ", "no-at", null)).size());
            assertEquals(2, validator.validate(new TaskAssignmentDto(0L, null)).size());
            assertTrue(validator.validate(new UserDto("Лена", "lena@example.org", Role.TESTER)).isEmpty());
        }
    }
}
