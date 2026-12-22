package ru.bmstu.reactive.client;

import io.netty.channel.ChannelOption;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.*;
import reactor.core.publisher.*;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;
import ru.bmstu.reactive.model.Task;

@Component
public class CatalogClient {
    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);
    private final WebClient web;

    public CatalogClient(WebClient.Builder builder, @Value("${tasks.base-url}") String url) {
        var http = HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 1000)
                .responseTimeout(Duration.ofSeconds(3));
        this.web = builder.baseUrl(url).clientConnector(new ReactorClientHttpConnector(http))
                .filter((request, next) -> Mono.deferContextual(ctx -> {
                    String id = ctx.getOrDefault("requestId", "local");
                    var tagged = ClientRequest.from(request).header("X-Request-Id", id)
                            .header("X-Client", "task-client").build();
                    log.info("{} GET {}", id, tagged.url().getPath());
                    return next.exchange(tagged);
                })).build();
    }

    public static boolean temporary(Throwable e) {
        return e instanceof WebClientRequestException || e instanceof TimeoutException
                || (e instanceof WebClientResponseException http && http.getStatusCode().is5xxServerError());
    }

    private Retry retry(AtomicBoolean started) {
        return Retry.backoff(2, Duration.ofMillis(150)).jitter(0)
                .filter(e -> !started.get() && temporary(e))
                .onRetryExhaustedThrow((spec, signal) -> signal.failure());
    }

    public Mono<Task> get(long id) {
        return web.get().uri("/api/feed/tasks/{id}", id).retrieve().bodyToMono(Task.class)
                .timeout(Duration.ofSeconds(4)).retryWhen(retry(new AtomicBoolean()));
    }

    public Flux<Task> tasks() {
        return Flux.defer(() -> {
            // После выдачи первой задачи повтор начала потока создал бы дубликаты.
            var started = new AtomicBoolean();
            return web.get().uri("/api/feed/tasks").accept(MediaType.APPLICATION_NDJSON)
                    .retrieve().bodyToFlux(Task.class).timeout(Duration.ofSeconds(4))
                    .doOnNext(task -> started.set(true)).retryWhen(retry(started));
        });
    }
}
