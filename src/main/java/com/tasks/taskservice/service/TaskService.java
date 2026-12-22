package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.type.TypeReference;
import com.tasks.taskservice.cache.CatalogCache;
import org.springframework.context.ApplicationEventPublisher;

@Service
@Transactional(readOnly = true)
public class TaskService {
    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final CatalogCache cache;
    private final ApplicationEventPublisher events;

    public TaskService(
            TaskRepository tasks,
            ProjectRepository projects,
            CatalogCache cache,
            ApplicationEventPublisher events) {
        this.tasks = tasks;
        this.projects = projects;
        this.cache = cache;
        this.events = events;
    }

    public TaskResponse get(Long id) {
        return cache.read("tasks:" + id, 300, new TypeReference<>() {},
                () -> TaskResponse.from(tasks.findById(id)
                            .orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"))));
    }

    public List<TaskResponse> all() {
        return cache.read("tasks", 60, new TypeReference<>() {},
                () -> tasks.findAllByOrderByIdAsc().stream().map(TaskResponse::from).toList());
    }

    public List<TaskResponse> inProject(Long projectId) {
        projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
        return tasks.findByProjectIdOrderByIdAsc(projectId).stream().map(TaskResponse::from).toList();
    }

    @Transactional
    public TaskResponse create(Long projectId, TaskDto dto) {
        Project project = projects.lockById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
        return save(null, project, dto, TaskStatus.OPEN);
    }

    @Transactional
    public TaskResponse update(Long id, TaskDto dto) {
        Task task = tasks.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"));
        Project project = projects.lockById(task.getProjectId()).orElseThrow();
        if (task.getStatus() == TaskStatus.COMPLETED) throw new ConflictException("Задача уже завершена");
        return save(id, project, dto, task.getStatus());
    }

    @Transactional
    public void delete(Long id) {
        Task task = tasks.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"));
        if (task.getStatus() != TaskStatus.OPEN) throw new ConflictException("У задачи есть назначение");
        tasks.deleteById(id);
        events.publishEvent(new CatalogCache.Changed("tasks", id));
    }

    private TaskResponse save(Long id, Project project, TaskDto dto, TaskStatus status) {
        if (project.getStatus() == ProjectStatus.CLOSED) throw new ConflictException("Проект закрыт");
        if (dto.dueDate().isBefore(project.getStartDate()) || dto.dueDate().isAfter(project.getEndDate())) {
            throw new ConflictException("Срок задачи вне периода проекта");
        }
        var saved = tasks.save(new Task(id, project.getId(), dto.title().strip(),
                dto.description(), dto.priority(), dto.dueDate(), status));
        events.publishEvent(new CatalogCache.Changed("tasks", saved.getId()));
        return TaskResponse.from(saved);
    }
}
