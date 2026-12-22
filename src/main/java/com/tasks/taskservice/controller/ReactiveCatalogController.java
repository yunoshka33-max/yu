package com.tasks.taskservice.controller;

import com.tasks.taskservice.dto.TaskResponse;
import com.tasks.taskservice.service.TaskService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.*;
import reactor.core.scheduler.Schedulers;

@RestController
@RequestMapping("/api/feed")
public class ReactiveCatalogController {
    private final TaskService tasks;

    public ReactiveCatalogController(TaskService tasks) {
        this.tasks = tasks;
    }

    @GetMapping("/tasks/{id}")
    public Mono<TaskResponse> task(@PathVariable Long id) {
        return Mono.fromCallable(() -> tasks.get(id)).subscribeOn(Schedulers.boundedElastic());
    }

    // JPA и StringRedisTemplate блокируют поток, поэтому не вызываем их на event loop.
    @GetMapping(value = "/tasks", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Flux<TaskResponse> stream() {
        return Mono.fromCallable(tasks::all).subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable);
    }
}
