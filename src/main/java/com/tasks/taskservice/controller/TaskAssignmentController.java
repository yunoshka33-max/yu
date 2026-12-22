package com.tasks.taskservice.controller;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.service.TaskAssignmentService;
import jakarta.validation.Valid;
import java.util.List;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TaskAssignmentController {
    private final TaskAssignmentService service;

    public TaskAssignmentController(TaskAssignmentService service) {
        this.service = service;
    }

    @PostMapping("/assignments")
    public ResponseEntity<TaskAssignmentResponse> create(@Valid @RequestBody TaskAssignmentDto dto) {
        TaskAssignmentResponse item = service.create(dto);
        return ResponseEntity.created(URI.create("/api/assignments/" + item.id())).body(item);
    }

    @GetMapping("/assignments")
    public List<TaskAssignmentResponse> list() {
        return service.all();
    }

    @GetMapping("/assignments/{id}")
    public TaskAssignmentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/users/{id}/assignments")
    public List<TaskAssignmentResponse> forUser(@PathVariable Long id) {
        return service.forUser(id);
    }

    @PatchMapping("/assignments/{id}/status")
    public TaskAssignmentResponse change(@PathVariable Long id, @Valid @RequestBody StatusDto dto) {
        return service.change(id, dto.status());
    }
}
