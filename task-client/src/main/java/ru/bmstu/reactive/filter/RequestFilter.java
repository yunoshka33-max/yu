package ru.bmstu.reactive.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.*;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Component
public class RequestFilter implements WebFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestFilter.class);
    private final String token;

    public RequestFilter(@Value("${tasks.token}") String token) {
        if (token.isBlank()) throw new IllegalArgumentException("Нужен TASKS_TOKEN");
        this.token = token;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String id = UUID.randomUUID().toString();
        var request = exchange.getRequest();
        var response = exchange.getResponse();
        response.getHeaders().set("X-Request-Id", id);
        log.info("{} {} {}", id, request.getMethod(), request.getPath());
        if (!("Bearer " + token).equals(request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            return response.setComplete();
        }
        return chain.filter(exchange).contextWrite(ctx -> ctx.put("requestId", id));
    }
}
