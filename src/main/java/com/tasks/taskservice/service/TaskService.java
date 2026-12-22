package com.tasks.taskservice.service;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.exception.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TaskService {
    private final TaskRepository tasks;
    private final ProjectRepository projects;

    public TaskService(
            TaskRepository tasks,
            ProjectRepository projects) {
        this.tasks = tasks;
        this.projects = projects;
    }

    public TaskResponse get(Long id) {
        synchronized (tasks) {
            return TaskResponse.from(tasks.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Задача не найдена")));
        }
    }

    public List<TaskResponse> all() {
        synchronized (tasks) {
            return tasks.findAllByOrderByIdAsc().stream().map(TaskResponse::from).toList();
        }
    }

    public List<TaskResponse> inProject(Long projectId) {
        synchronized (tasks) {
            projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
            return tasks.findByProjectIdOrderByIdAsc(projectId).stream().map(TaskResponse::from).toList();
        }
    }

    public TaskResponse create(Long projectId, TaskDto dto) {
        synchronized (tasks) {
            Project project = projects.findById(projectId)
                    .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
            return save(null, project, dto, TaskStatus.OPEN);
        }
    }

    public TaskResponse update(Long id, TaskDto dto) {
        synchronized (tasks) {
            Task task = tasks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"));
            Project project = projects.findById(task.getProjectId()).orElseThrow();
            if (task.getStatus() == TaskStatus.COMPLETED) throw new ConflictException("Задача уже завершена");
            return save(id, project, dto, task.getStatus());
        }
    }

    public void delete(Long id) {
        synchronized (tasks) {
            Task task = tasks.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Задача не найдена"));
            if (task.getStatus() != TaskStatus.OPEN) throw new ConflictException("У задачи есть назначение");
            tasks.deleteById(id);
        }
    }

    private TaskResponse save(Long id, Project project, TaskDto dto, TaskStatus status) {
        if (project.getStatus() == ProjectStatus.CLOSED) throw new ConflictException("Проект закрыт");
        if (dto.dueDate().isBefore(project.getStartDate()) || dto.dueDate().isAfter(project.getEndDate())) {
            throw new ConflictException("Срок задачи вне периода проекта");
        }
        var saved = tasks.save(new Task(id, project.getId(), dto.title().strip(),
                dto.description(), dto.priority(), dto.dueDate(), status));
        return TaskResponse.from(saved);
    }
}
