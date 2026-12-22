package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.TaskAssignment;
import java.util.*;
import org.springframework.stereotype.Repository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class TaskAssignmentRepository {
    private final Map<Long, TaskAssignment> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public TaskAssignment save(TaskAssignment item) {
        if (item.getId() == null) item.setId(sequence.incrementAndGet());
        data.put(item.getId(), item);
        return item;
    }

    public Optional<TaskAssignment> findById(Long id) {
        return Optional.ofNullable(data.get(id));
    }

    public List<TaskAssignment> findAllByOrderByIdAsc() {
        return data.values().stream().sorted(Comparator.comparing(TaskAssignment::getId)).toList();
    }

    public List<TaskAssignment> findByUserIdOrderByIdAsc(Long userId) {
        return findAllByOrderByIdAsc().stream().filter(a -> a.getUserId().equals(userId)).toList();
    }
}
