package ru.bmstu.reactive.service;

import org.springframework.stereotype.Service;
import reactor.core.publisher.*;
import ru.bmstu.reactive.client.CatalogClient;
import ru.bmstu.reactive.model.Result;

@Service
public class SelectionService {
    private final CatalogClient catalog;

    public SelectionService(CatalogClient catalog) {
        this.catalog = catalog;
    }

    public Mono<Result> task(long id) {
        return catalog.get(id).map(Result::ok)
                .onErrorResume(CatalogClient::temporary, e -> Mono.just(Result.unavailable()));
    }

    public Flux<Result> byPriority(String priority) {
        return catalog.tasks().filter(task -> priority.equals("ALL") || priority.equals(task.priority())).map(Result::ok)
                .onErrorResume(CatalogClient::temporary, e -> Flux.just(Result.unavailable()));
    }
}
