package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ProjectService {
    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public ProjectService(
            ProjectRepository projects,
            TaskRepository tasks) {
        this.projects = projects;
        this.tasks = tasks;
    }

    public ProjectResponse get(Long id) {
        synchronized (tasks) {
            return ProjectResponse.from(projects.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Проект не найден")));
        }
    }

    public List<ProjectResponse> all() {
        synchronized (tasks) {
            return projects.findAllByOrderByIdAsc().stream().map(ProjectResponse::from).toList();
        }
    }

    public ProjectResponse create(ProjectDto dto) {
        synchronized (tasks) {
            return save(null, dto);
        }
    }

    public ProjectResponse update(Long id, ProjectDto dto) {
        synchronized (tasks) {
            projects.findById(id).orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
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
    }

    public void delete(Long id) {
        synchronized (tasks) {
            projects.findById(id).orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
            if (!tasks.findByProjectIdOrderByIdAsc(id).isEmpty()) {
                throw new ConflictException("В проекте есть задачи");
            }
            projects.deleteById(id);
        }
    }

    private ProjectResponse save(Long id, ProjectDto dto) {
        if (dto.endDate().isBefore(dto.startDate())) {
            throw new IllegalArgumentException("Дата завершения раньше даты начала");
        }
        var saved = projects.save(new Project(id, dto.name().strip(), dto.description(),
                dto.startDate(), dto.endDate(), dto.status()));
        return ProjectResponse.from(saved);
    }
}
