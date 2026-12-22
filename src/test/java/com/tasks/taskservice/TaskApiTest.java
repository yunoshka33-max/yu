package com.tasks.taskservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tasks.taskservice.dto.*;
import com.tasks.taskservice.model.*;
import com.tasks.taskservice.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named = "TASKS_INTEGRATION", matches = "true")
class TaskApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ProjectService projects;
    @Autowired TaskService tasks;
    @Autowired UserService users;
    @Autowired TaskAssignmentService assignments;
    private final LocalDate start = LocalDate.now();
    private final ProjectDto active = new ProjectDto("Релиз", "План", start, start.plusDays(7), ProjectStatus.ACTIVE);
    private final ProjectDto closed = new ProjectDto("Релиз", "План", start, start.plusDays(7), ProjectStatus.CLOSED);
    private final TaskDto task = new TaskDto("Прототип", "Форма входа", Priority.HIGH, start.plusDays(3));

    private UserDto person() {
        return new UserDto("Ирина", UUID.randomUUID() + "@example.org", Role.DEVELOPER);
    }

    private long create(String path, Object dto) throws Exception {
        var response = mvc.perform(post("/api/" + path).contentType("application/json")
                        .content(mapper.writeValueAsBytes(dto)))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = mapper.readTree(response.getContentAsByteArray()).get("id").asLong();
        String kind = path.substring(path.lastIndexOf('/') + 1);
        assertEquals("/api/" + kind + "/" + id, response.getHeader("Location"));
        return id;
    }

    private void reject(String path, Object dto, int code) throws Exception {
        mvc.perform(post("/api/" + path).contentType("application/json").content(mapper.writeValueAsBytes(dto)))
                .andExpect(status().is(code)).andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void crudAndLinks() throws Exception {
        long p = create("projects", active);
        long t = create("projects/" + p + "/tasks", task);
        long u = create("users", person());
        mvc.perform(get("/api/projects/" + p + "/tasks")).andExpect(jsonPath("$[0].id").value(t));
        mvc.perform(delete("/api/projects/" + p)).andExpect(status().isConflict());
        var changes = new LinkedHashMap<String, Object>();
        changes.put("tasks/" + t, new TaskDto("Страница", "Макет", Priority.LOW, start));
        changes.put("users/" + u, person());
        changes.put("projects/" + p, closed);
        for (var change : changes.entrySet()) {
            var path = "/api/" + change.getKey();
            var collection = path.substring(0, path.lastIndexOf('/'));
            mvc.perform(get(collection)).andExpect(jsonPath("$").isArray());
            mvc.perform(get(path)).andExpect(status().isOk());
            var data = mapper.writeValueAsBytes(change.getValue());
            mvc.perform(put(path).contentType("application/json").content(data)).andExpect(status().isOk());
            mvc.perform(delete(path)).andExpect(status().isNoContent());
            mvc.perform(delete(path)).andExpect(status().isNotFound());
            mvc.perform(get(path)).andExpect(status().isNotFound());
            mvc.perform(put(path).contentType("application/json").content(data)).andExpect(status().isNotFound());
        }
    }

    @Test
    void validatesProjectUserAndForeignKeys() throws Exception {
        reject("projects", new ProjectDto("План", "Тест", start, start.minusDays(1), ProjectStatus.ACTIVE), 400);
        reject("users", new UserDto("Ира", "bad", Role.TESTER), 400);
        var user = person();
        long u = create("users", user);
        reject("users", new UserDto(user.name(), user.email().toUpperCase(Locale.ROOT), Role.TESTER), 409);
        reject("projects/999999999/tasks", task, 404);
        long p = create("projects", active);
        reject("projects/" + p + "/tasks", new TaskDto("Тест", "API", Priority.HIGH, start.plusDays(8)), 409);
        long t = create("projects/" + p + "/tasks", task);
        reject("assignments", new TaskAssignmentDto(999999999L, u), 404);
        reject("assignments", new TaskAssignmentDto(t, 999999999L), 404);
        assertEquals(TaskStatus.OPEN, tasks.get(t).status());
        mvc.perform(get("/api/users/999999999/assignments")).andExpect(status().isNotFound());
        mvc.perform(post("/api/users").contentType("application/json").content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assignmentStateMachine() throws Exception {
        long p = create("projects", active);
        long t = create("projects/" + p + "/tasks", task);
        long u = create("users", person());
        var data = new TaskAssignmentDto(t, u);
        long a = create("assignments", data);
        reject("assignments", data, 409);
        mvc.perform(get("/api/users/" + u + "/assignments")).andExpect(jsonPath("$[0].id").value(a));
        mvc.perform(get("/api/assignments/" + a)).andExpect(jsonPath("$.assignedAt").exists());
        mvc.perform(delete("/api/users/" + u)).andExpect(status().isConflict());
        mvc.perform(delete("/api/tasks/" + t)).andExpect(status().isConflict());
        mvc.perform(put("/api/projects/" + p).contentType("application/json")
                .content(mapper.writeValueAsBytes(closed))).andExpect(status().isConflict());
        var url = "/api/assignments/" + a + "/status";
        mvc.perform(patch(url).contentType("application/json").content(mapper.writeValueAsBytes(
                new StatusDto(TaskStatus.COMPLETED)))).andExpect(status().isConflict());
        for (var next : List.of(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED)) {
            mvc.perform(patch(url).contentType("application/json").content(mapper.writeValueAsBytes(new StatusDto(next))))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(next.name()));
            assertEquals(next, tasks.get(t).status());
        }
        projects.update(p, closed);
        reject("projects/" + p + "/tasks", task, 409);
    }

    @Test
    void onlyOneAssigneeWins() throws Exception {
        long p = projects.create(active).id();
        long t = tasks.create(p, task).id();
        long u1 = users.create(person()).id();
        long u2 = users.create(person()).id();
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (long user : List.of(u1, u2)) {
                results.add(pool.submit(() -> {
                    gate.await();
                    return mvc.perform(post("/api/assignments").contentType("application/json")
                            .content(mapper.writeValueAsBytes(new TaskAssignmentDto(t, user))))
                            .andReturn().getResponse().getStatus();
                }));
            }
            gate.countDown();
            assertEquals(List.of(201, 409), List.of(results.get(0).get(), results.get(1).get())
                    .stream().sorted().toList());
            assertEquals(1, assignments.forUser(u1).size() + assignments.forUser(u2).size());
        }
    }

    @Autowired org.springframework.transaction.PlatformTransactionManager tx;

    @Test
    void assignmentAndStatusRollBackTogether() {
        long p = projects.create(active).id();
        long t = tasks.create(p, task).id();
        long u = users.create(person()).id();
        new org.springframework.transaction.support.TransactionTemplate(tx).executeWithoutResult(status -> {
            assignments.create(new TaskAssignmentDto(t, u));
            assertEquals(TaskStatus.ASSIGNED, assignments.forUser(u).getFirst().status());
            status.setRollbackOnly();
        });
        assertTrue(assignments.forUser(u).isEmpty());
        assertEquals(TaskStatus.OPEN, tasks.get(t).status());
        assignments.create(new TaskAssignmentDto(t, u));
    }

    @Autowired org.springframework.data.redis.core.StringRedisTemplate redis;
    @Autowired com.tasks.taskservice.cache.CatalogCache cache;
    @org.springframework.beans.factory.annotation.Value("${tasks.cache.prefix}") String prefix;

    @Test
    void cacheHitAvoidsSecondLoad() {
        var reads = new java.util.concurrent.atomic.AtomicInteger();
        String key = "test:" + UUID.randomUUID();
        for (int i = 0; i < 2; i++) {
            int result = cache.read(key, 5, new com.fasterxml.jackson.core.type.TypeReference<Integer>() {},
                    reads::incrementAndGet);
            assertEquals(1, result);
        }
        assertEquals(1, reads.get());
    }

    @Test
    void cacheInvalidationOnlyAfterCommit() {
        long p = projects.create(active).id();
        long t = tasks.create(p, task).id();
        long u = users.create(person()).id();
        tasks.all();
        tasks.get(t);
        var list = prefix + "tasks";
        var detail = list + ":" + t;
        assertTrue(redis.getExpire(list) > 0 && redis.getExpire(list) <= 60);
        assertTrue(redis.getExpire(detail) > 0 && redis.getExpire(detail) <= 300);
        new org.springframework.transaction.support.TransactionTemplate(tx).executeWithoutResult(status -> {
            assignments.create(new TaskAssignmentDto(t, u));
            status.setRollbackOnly();
        });
        assertTrue(redis.hasKey(detail));
        assertEquals(TaskStatus.OPEN, tasks.get(t).status());
        assignments.create(new TaskAssignmentDto(t, u));
        assertFalse(redis.hasKey(detail));
        assertFalse(redis.hasKey(list));
        assertEquals(TaskStatus.ASSIGNED, tasks.get(t).status());
    }

    @Autowired com.tasks.taskservice.project.ProjectJournal journal;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired org.springframework.kafka.core.KafkaTemplate<String, String> kafka;
    @org.springframework.beans.factory.annotation.Value("${tasks.topic}") String topic;

    @Test
    void duplicateDeliveryLeavesTwoUniqueEvents() throws Exception {
        long p = projects.create(active).id();
        long t = tasks.create(p, task).id();
        long u = users.create(person()).id();
        long a = assignments.create(new TaskAssignmentDto(t, u)).id();
        org.awaitility.Awaitility.await().atMost(25, TimeUnit.SECONDS)
                .until(() -> journal.entries(p).size() == 1);
        String json = jdbc.queryForObject("SELECT payload FROM assignment_outbox WHERE assignment_id = ?",
                String.class, a);
        kafka.send(topic, Long.toString(a), json).get(10, TimeUnit.SECONDS);
        assignments.change(a, TaskStatus.IN_PROGRESS);
        assignments.change(a, TaskStatus.COMPLETED);
        org.awaitility.Awaitility.await().atMost(20, TimeUnit.SECONDS)
                .until(() -> journal.entries(p).stream().anyMatch(e -> e.kind().equals("TaskCompleted")));
        var history = journal.entries(p);
        assertEquals(List.of("TaskAssigned", "TaskCompleted"), history.stream().map(e -> e.kind()).toList());
        assertEquals(2, history.stream().map(e -> e.eventId()).distinct().count());
    }
}
