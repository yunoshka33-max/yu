package com.tasks.taskservice.controller;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.service.ProjectService;
import jakarta.validation.Valid;
import java.util.List;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ProjectController {
    private final ProjectService service;

    public ProjectController(ProjectService service) {
        this.service = service;
    }

    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectDto dto) {
        ProjectResponse item = service.create(dto);
        return ResponseEntity.created(URI.create("/api/projects/" + item.id())).body(item);
    }

    @GetMapping("/projects")
    public List<ProjectResponse> list() {
        return service.all();
    }

    @GetMapping("/projects/{id}")
    public ProjectResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/projects/{id}")
    public ProjectResponse update(@PathVariable Long id, @Valid @RequestBody ProjectDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
