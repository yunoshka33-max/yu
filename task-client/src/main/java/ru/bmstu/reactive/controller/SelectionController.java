package ru.bmstu.reactive.controller;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.*;
import ru.bmstu.reactive.model.Result;
import ru.bmstu.reactive.service.SelectionService;

@RestController
@RequestMapping("/client/tasks")
public class SelectionController {
    private final SelectionService service;

    public SelectionController(SelectionService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public Mono<Result> task(@PathVariable long id) {
        return service.task(id);
    }

    @GetMapping(produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Flux<Result> list(@RequestParam(defaultValue = "ALL") String priority) {
        if (!java.util.Set.of("ALL", "LOW", "MEDIUM", "HIGH").contains(priority)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return service.byPriority(priority);
    }

    @ExceptionHandler(WebClientResponseException.class)
    public ResponseEntity<Result> remoteError(WebClientResponseException error) {
        return ResponseEntity.status(error.getStatusCode()).body(new Result(null, "Ошибка запроса к задачам"));
    }
}
