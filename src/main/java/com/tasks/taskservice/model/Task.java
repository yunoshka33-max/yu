package com.tasks.taskservice.model;

import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long projectId;
    private String title;
    private String description;
    @Enumerated(EnumType.STRING)
    private Priority priority;
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    protected Task() {}

    public Task(Long id,
            Long projectId, String title, String description, Priority priority, LocalDate dueDate, TaskStatus status) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.dueDate = dueDate;
        this.status = status;
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Priority getPriority() { return priority; }
    public LocalDate getDueDate() { return dueDate; }
    public TaskStatus getStatus() { return status; }

    public Task withStatus(TaskStatus next) {
        return new Task(id, projectId, title, description, priority, dueDate, next);
    }
}
