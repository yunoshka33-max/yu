package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;
    private final TaskAssignmentRepository assignments;

    public UserService(
            UserRepository users,
            TaskAssignmentRepository assignments) {
        this.users = users;
        this.assignments = assignments;
    }

    public UserResponse get(Long id) {
        return UserResponse.from(users.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден")));
    }

    public List<UserResponse> all() {
        return users.findAllByOrderByIdAsc().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse create(UserDto dto) {
        return save(null, dto);
    }

    @Transactional
    public UserResponse update(Long id, UserDto dto) {
        users.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        return save(id, dto);
    }

    @Transactional
    public void delete(Long id) {
        users.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        if (!assignments.findByUserIdOrderByIdAsc(id).isEmpty()) {
            throw new ConflictException("У пользователя есть назначения");
        }
        users.deleteById(id);
    }

    private UserResponse save(Long id, UserDto dto) {
        String email = dto.email().strip().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).filter(u -> !u.getId().equals(id)).isPresent()) {
            throw new ConflictException("Эта почта уже зарегистрирована");
        }
        return UserResponse.from(users.save(new User(id, dto.name().strip(), email, dto.role())));
    }
}
