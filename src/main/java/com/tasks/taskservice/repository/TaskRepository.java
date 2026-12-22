package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.Task;
import java.util.*;
import org.springframework.stereotype.Repository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class TaskRepository {
    private final Map<Long, Task> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Task save(Task item) {
        if (item.getId() == null) item.setId(sequence.incrementAndGet());
        data.put(item.getId(), item);
        return item;
    }

    public Optional<Task> findById(Long id) {
        return Optional.ofNullable(data.get(id));
    }

    public List<Task> findAllByOrderByIdAsc() {
        return data.values().stream().sorted(Comparator.comparing(Task::getId)).toList();
    }

    public void deleteById(Long id) {
        data.remove(id);
    }

    public List<Task> findByProjectIdOrderByIdAsc(Long projectId) {
        return findAllByOrderByIdAsc().stream().filter(t -> t.getProjectId().equals(projectId)).toList();
    }
}
