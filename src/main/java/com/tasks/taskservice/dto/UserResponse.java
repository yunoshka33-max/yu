package com.tasks.taskservice.dto;

import com.tasks.taskservice.model.*;

public record UserResponse(
        Long id, String name, String email, Role role) {
    public static UserResponse from(User item) {
        return new UserResponse(
                item.getId(),
                item.getName(),
                item.getEmail(),
                item.getRole());
    }
}
