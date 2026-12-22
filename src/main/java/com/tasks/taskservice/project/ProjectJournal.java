package com.tasks.taskservice.project;

import com.tasks.taskservice.service.ProjectService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ProjectJournal {
    public record Entry(UUID eventId, Long assignmentId, String kind, Instant occurredAt) {}
    private final ProjectService projects;
    private final JdbcTemplate jdbc;

    public ProjectJournal(ProjectService projects, JdbcTemplate jdbc) {
        this.projects = projects;
        this.jdbc = jdbc;
    }

    public List<Entry> entries(Long projectId) {
        projects.get(projectId);
        return jdbc.query("""
                SELECT event_id, assignment_id, kind, occurred_at FROM project_events
                WHERE project_id = ? ORDER BY occurred_at, event_id
                """, (rs, i) -> new Entry(rs.getObject(1, UUID.class), rs.getLong(2),
                rs.getString(3), rs.getTimestamp(4).toInstant()), projectId);
    }
}
