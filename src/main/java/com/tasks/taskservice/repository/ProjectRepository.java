package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.Project;
import java.util.*;
import org.springframework.stereotype.Repository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class ProjectRepository {
    private final Map<Long, Project> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Project save(Project item) {
        if (item.getId() == null) item.setId(sequence.incrementAndGet());
        data.put(item.getId(), item);
        return item;
    }

    public Optional<Project> findById(Long id) {
        return Optional.ofNullable(data.get(id));
    }

    public List<Project> findAllByOrderByIdAsc() {
        return data.values().stream().sorted(Comparator.comparing(Project::getId)).toList();
    }

    public void deleteById(Long id) {
        data.remove(id);
    }
}
