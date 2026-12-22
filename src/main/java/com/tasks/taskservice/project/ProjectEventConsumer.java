package com.tasks.taskservice.project;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tasks.taskservice.assignment.AssignmentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;

@Component
public class ProjectEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(ProjectEventConsumer.class);
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbc;

    public ProjectEventConsumer(ObjectMapper mapper, JdbcTemplate jdbc) {
        this.mapper = mapper;
        this.jdbc = jdbc;
    }

    @KafkaListener(topics = "${tasks.topic}")
    @Transactional
    public void consume(String json) throws JsonProcessingException {
        var event = mapper.readValue(json, AssignmentEvent.class);
        int inserted = jdbc.update("""
                INSERT INTO project_events(event_id, assignment_id, project_id, kind, occurred_at)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT (event_id) DO NOTHING
                """, event.eventId(), event.assignmentId(), event.projectId(),
                event.kind(), Timestamp.from(event.occurredAt()));
        log.info("{} {} {}", inserted == 1 ? "Принято" : "Повтор", event.kind(), event.eventId());
    }
}
