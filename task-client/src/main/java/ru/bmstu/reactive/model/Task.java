package ru.bmstu.reactive.model;

import java.time.LocalDate;

public record Task(Long id, Long projectId, String title, String description,
                   String priority, LocalDate dueDate, String status) {}
