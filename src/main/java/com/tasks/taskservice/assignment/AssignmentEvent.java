package com.tasks.taskservice.assignment;

import java.time.Instant;
import java.util.UUID;

public record AssignmentEvent(UUID eventId, String kind, Long assignmentId,
                           Long taskId, Long userId, Long projectId, Instant occurredAt) {}
