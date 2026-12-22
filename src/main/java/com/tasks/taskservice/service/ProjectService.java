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
public class ProjectService {
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final CatalogCache cache;
    private final ApplicationEventPublisher events;

    public ProjectService(
            ProjectRepository projects,
            TaskRepository tasks,
            CatalogCache cache,
            ApplicationEventPublisher events) {
        this.projects = projects;
        this.tasks = tasks;
        this.cache = cache;
        this.events = events;
    }

    public ProjectResponse get(Long id) {
        return cache.read("projects:" + id, 300, new TypeReference<>() {},
                () -> ProjectResponse.from(projects.findById(id)
                            .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"))));
    }

    public List<ProjectResponse> all() {
        return cache.read("projects", 60, new TypeReference<>() {},
                () -> projects.findAllByOrderByIdAsc().stream().map(ProjectResponse::from).toList());
    }

    @Transactional
    public ProjectResponse create(ProjectDto dto) {
        return save(null, dto);
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectDto dto) {
        projects.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
        for (Task task : tasks.findByProjectIdOrderByIdAsc(id)) {
            if (dto.status() == ProjectStatus.CLOSED && task.getStatus() != TaskStatus.COMPLETED) {
                throw new ConflictException("В проекте есть незавершённые задачи");
            }
            if (task.getDueDate().isBefore(dto.startDate()) || task.getDueDate().isAfter(dto.endDate())) {
                throw new ConflictException("Изменение периода исключит срок существующей задачи");
            }
        }
        return save(id, dto);
    }

    @Transactional
    public void delete(Long id) {
        projects.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
        if (!tasks.findByProjectIdOrderByIdAsc(id).isEmpty()) {
            throw new ConflictException("В проекте есть задачи");
        }
        projects.deleteById(id);
        events.publishEvent(new CatalogCache.Changed("projects", id));
    }

    private ProjectResponse save(Long id, ProjectDto dto) {
        if (dto.endDate().isBefore(dto.startDate())) {
            throw new IllegalArgumentException("Дата завершения раньше даты начала");
        }
        var saved = projects.save(new Project(id, dto.name().strip(), dto.description(),
                dto.startDate(), dto.endDate(), dto.status()));
        events.publishEvent(new CatalogCache.Changed("projects", saved.getId()));
        return ProjectResponse.from(saved);
    }
}
