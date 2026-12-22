package ru.bmstu.reactive;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.*;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import ru.bmstu.reactive.client.CatalogClient;
import ru.bmstu.reactive.controller.SelectionController;
import ru.bmstu.reactive.filter.RequestFilter;
import ru.bmstu.reactive.service.SelectionService;
import static org.junit.jupiter.api.Assertions.*;

class SelectionTest {
    private static final String TASK = """
            {"id":1,"projectId":2,"title":"Сборка","description":"API","priority":"HIGH","status":"OPEN"}
            """;

    private SelectionService service(ExchangeFunction exchange) {
        return new SelectionService(new CatalogClient(
                WebClient.builder().exchangeFunction(exchange), "http://localhost:8080"));
    }

    @Test
    void authHeadersAndSingleTask() {
        var service = service(request -> {
            assertNotNull(request.headers().getFirst("X-Request-Id"));
            assertEquals("task-client", request.headers().getFirst("X-Client"));
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json").body(TASK).build());
        });
        var client = WebTestClient.bindToController(new SelectionController(service))
                .webFilter(new RequestFilter("local")).build();
        client.get().uri("/client/tasks/1").exchange().expectStatus().isUnauthorized();
        client.get().uri("/client/tasks/1").header("Authorization", "Bearer local")
                .exchange().expectStatus().isOk().expectHeader().exists("X-Request-Id")
                .expectBody().jsonPath("$.task.id").isEqualTo(1);
    }

    @Test
    void streamSelectsByPriority() {
        var s = service(r -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", "application/x-ndjson").body(TASK + TASK.replace("HIGH", "LOW")).build()));
        StepVerifier.create(s.byPriority("HIGH")).expectNextMatches(item -> item.task().priority().equals("HIGH"))
                .verifyComplete();
    }

    @Test
    void retryTwiceAndReturnFallback() {
        var count = new AtomicInteger();
        var s = service(r -> {
            count.incrementAndGet();
            return Mono.just(ClientResponse.create(HttpStatus.SERVICE_UNAVAILABLE).build());
        });
        StepVerifier.create(s.task(1)).expectNextMatches(item -> item.task() == null).verifyComplete();
        assertEquals(3, count.get());
    }

    @Test
    void missingTaskDoesNotRetry() {
        var count = new AtomicInteger();
        var s = service(r -> {
            count.incrementAndGet();
            return Mono.just(ClientResponse.create(HttpStatus.NOT_FOUND).build());
        });
        StepVerifier.create(s.task(2)).expectError(WebClientResponseException.NotFound.class).verify();
        assertEquals(1, count.get());
    }
}
