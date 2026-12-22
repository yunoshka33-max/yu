package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {
    private final UserRepository users;
    private final TaskAssignmentRepository assignments;
    private final TaskRepository tasks;

    public UserService(
            UserRepository users,
            TaskAssignmentRepository assignments,
            TaskRepository tasks) {
        this.users = users;
        this.assignments = assignments;
        this.tasks = tasks;
    }

    public UserResponse get(Long id) {
        synchronized (tasks) {
            return UserResponse.from(users.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден")));
        }
    }

    public List<UserResponse> all() {
        synchronized (tasks) {
            return users.findAllByOrderByIdAsc().stream().map(UserResponse::from).toList();
        }
    }

    public UserResponse create(UserDto dto) {
        synchronized (tasks) {
            return save(null, dto);
        }
    }

    public UserResponse update(Long id, UserDto dto) {
        synchronized (tasks) {
            users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
            return save(id, dto);
        }
    }

    public void delete(Long id) {
        synchronized (tasks) {
            users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
            if (!assignments.findByUserIdOrderByIdAsc(id).isEmpty()) {
                throw new ConflictException("У пользователя есть назначения");
            }
            users.deleteById(id);
        }
    }

    private UserResponse save(Long id, UserDto dto) {
        String email = dto.email().strip().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).filter(u -> !u.getId().equals(id)).isPresent()) {
            throw new ConflictException("Эта почта уже зарегистрирована");
        }
        return UserResponse.from(users.save(new User(id, dto.name().strip(), email, dto.role())));
    }
}
