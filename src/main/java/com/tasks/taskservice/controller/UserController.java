package com.tasks.taskservice.controller;

import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserDto dto) {
        UserResponse item = service.create(dto);
        return ResponseEntity.created(URI.create("/api/users/" + item.id())).body(item);
    }

    @GetMapping("/users")
    public List<UserResponse> list() {
        return service.all();
    }

    @GetMapping("/users/{id}")
    public UserResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/users/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
