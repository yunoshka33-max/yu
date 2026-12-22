package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import com.tasks.taskservice.cache.CatalogCache;
import org.springframework.context.ApplicationEventPublisher;
import java.time.Clock;
import com.tasks.taskservice.assignment.AssignmentOutbox;

@Service
@Transactional(readOnly = true)
public class TaskAssignmentService {
    private final TaskAssignmentRepository assignments;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final AssignmentOutbox outbox;

    public TaskAssignmentService(
            TaskAssignmentRepository assignments,
            TaskRepository tasks,
            UserRepository users,
            Clock clock,
            ApplicationEventPublisher events,
            AssignmentOutbox outbox) {
        this.assignments = assignments;
        this.tasks = tasks;
        this.users = users;
        this.clock = clock;
        this.events = events;
        this.outbox = outbox;
    }

    public TaskAssignmentResponse get(Long id) {
        return TaskAssignmentResponse.from(assignments.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Назначение не найдено")));
    }

    public List<TaskAssignmentResponse> all() {
        return assignments.findAllByOrderByIdAsc().stream().map(TaskAssignmentResponse::from).toList();
    }

    public List<TaskAssignmentResponse> forUser(Long id) {
        users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        return assignments.findByUserIdOrderByIdAsc(id).stream()
                .map(TaskAssignmentResponse::from).toList();
    }

    @Transactional
    public TaskAssignmentResponse create(TaskAssignmentDto dto) {
        // Сериализуем конкурирующие назначения даже до появления первой строки назначения.
        Task task = tasks.lockById(dto.taskId())
                .orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"));
        users.lockById(dto.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        if (task.getStatus() != TaskStatus.OPEN) {
            throw new ConflictException("У задачи уже есть исполнитель");
        }
        var assignment = new TaskAssignment(null, dto.taskId(), dto.userId(),
                clock.instant(), TaskStatus.ASSIGNED);
        return persist(task, assignment);
    }

    @Transactional
    public TaskAssignmentResponse change(Long id, TaskStatus next) {
        TaskAssignment current = assignments.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Назначение не найдено"));
        Task task = tasks.lockById(current.getTaskId()).orElseThrow();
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

    private TaskAssignmentResponse persist(Task task, TaskAssignment assignment) {
        TaskAssignment saved = assignments.save(assignment);
        tasks.save(task.withStatus(saved.getStatus()));
        events.publishEvent(new CatalogCache.Changed("tasks", task.getId()));
        if (saved.getStatus() == TaskStatus.ASSIGNED) {
            outbox.record(saved, task.getProjectId(), "TaskAssigned");
        } else if (saved.getStatus() == TaskStatus.COMPLETED) {
            outbox.record(saved, task.getProjectId(), "TaskCompleted");
        }
        return TaskAssignmentResponse.from(saved);
    }
}
