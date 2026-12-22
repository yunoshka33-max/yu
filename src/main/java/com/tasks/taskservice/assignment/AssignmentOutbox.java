package com.tasks.taskservice.assignment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tasks.taskservice.model.TaskAssignment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.UUID;

@Component
public class AssignmentOutbox {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final Clock clock;

    public AssignmentOutbox(JdbcTemplate jdbc, ObjectMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(TaskAssignment assignment, Long projectId, String kind) {
        var event = new AssignmentEvent(UUID.randomUUID(), kind, assignment.getId(),
                assignment.getTaskId(), assignment.getUserId(), projectId, clock.instant());
        try {
            jdbc.update("INSERT INTO assignment_outbox(event_id, assignment_id, payload) VALUES (?,?,?)",
                    event.eventId(), assignment.getId(), json.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Событие не сериализовано", e);
        }
    }
}
