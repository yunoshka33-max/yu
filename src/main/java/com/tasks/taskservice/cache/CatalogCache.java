package com.tasks.taskservice.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

@Component
public class CatalogCache {
    public record Changed(String collection, Long id) {}

    private static final Logger log = LoggerFactory.getLogger(CatalogCache.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final String prefix;

    public CatalogCache(StringRedisTemplate redis, ObjectMapper mapper,
                        @Value("${tasks.cache.prefix}") String prefix) {
        this.redis = redis;
        this.mapper = mapper;
        this.prefix = prefix;
    }

    public <T> T read(String key, int seconds, TypeReference<T> type, Supplier<T> database) {
        String full = prefix + key;
        try {
            String json = redis.opsForValue().get(full);
            if (json != null) {
                log.info("Redis HIT {}", full);
                return mapper.readValue(json, type);
            }
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("Кэш недоступен, чтение из БД: {}", e.getMessage());
            return database.get();
        }
        log.info("Redis MISS {}", full);
        T value = database.get();
        try {
            redis.opsForValue().set(full, mapper.writeValueAsString(value), Duration.ofSeconds(seconds));
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("Не удалось заполнить кэш: {}", e.getMessage());
        }
        return value;
    }

    // Срабатывает после COMMIT. При откате верные данные остаются в Redis.
    @TransactionalEventListener
    public void invalidate(Changed event) {
        String list = prefix + event.collection();
        try {
            redis.delete(List.of(list, list + ":" + event.id()));
        } catch (DataAccessException e) {
            log.warn("Ключи будут удалены по TTL: {}", e.getMessage());
        }
    }
}
