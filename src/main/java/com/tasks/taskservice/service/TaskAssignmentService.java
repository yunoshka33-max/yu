package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;
import java.time.Clock;

@Service
public class TaskAssignmentService {
    private final TaskAssignmentRepository assignments;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final Clock clock;

    public TaskAssignmentService(
            TaskAssignmentRepository assignments,
            TaskRepository tasks,
            UserRepository users,
            Clock clock) {
        this.assignments = assignments;
        this.tasks = tasks;
        this.users = users;
        this.clock = clock;
    }

    public TaskAssignmentResponse get(Long id) {
        synchronized (tasks) {
            return TaskAssignmentResponse.from(assignments.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Назначение не найдено")));
        }
    }

    public List<TaskAssignmentResponse> all() {
        synchronized (tasks) {
            return assignments.findAllByOrderByIdAsc().stream().map(TaskAssignmentResponse::from).toList();
        }
    }

    public List<TaskAssignmentResponse> forUser(Long id) {
        synchronized (tasks) {
            users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
            return assignments.findByUserIdOrderByIdAsc(id).stream()
                    .map(TaskAssignmentResponse::from).toList();
        }
    }

    public TaskAssignmentResponse create(TaskAssignmentDto dto) {
        synchronized (tasks) {
            // Сериализуем конкурирующие назначения даже до появления первой строки назначения.
            Task task = tasks.findById(dto.taskId())
                    .orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"));
            users.findById(dto.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
            if (task.getStatus() != TaskStatus.OPEN) {
                throw new ConflictException("У задачи уже есть исполнитель");
            }
            var assignment = new TaskAssignment(null, dto.taskId(), dto.userId(),
                    clock.instant(), TaskStatus.ASSIGNED);
            return persist(task, assignment);
        }
    }

    public TaskAssignmentResponse change(Long id, TaskStatus next) {
        synchronized (tasks) {
            TaskAssignment current = assignments.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Назначение не найдено"));
            Task task = tasks.findById(current.getTaskId()).orElseThrow();
            boolean allowed = switch (current.getStatus()) {
                case ASSIGNED -> next == TaskStatus.IN_PROGRESS;
                case IN_PROGRESS -> next == TaskStatus.COMPLETED;
                default -> false;
            };
            if (!allowed) {
                throw new ConflictException("Недопустимый переход " + current.getStatus() + " → " + next);
            }
            return persist(task, current.withStatus(next));
        }
    }

    private TaskAssignmentResponse persist(Task task, TaskAssignment assignment) {
        TaskAssignment saved = assignments.save(assignment);
        tasks.save(task.withStatus(saved.getStatus()));
        return TaskAssignmentResponse.from(saved);
    }
}
