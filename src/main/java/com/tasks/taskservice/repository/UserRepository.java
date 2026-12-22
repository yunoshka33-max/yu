package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.User;
import java.util.*;
import org.springframework.stereotype.Repository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class UserRepository {
    private final Map<Long, User> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public User save(User item) {
        if (item.getId() == null) item.setId(sequence.incrementAndGet());
        data.put(item.getId(), item);
        return item;
    }

    public Optional<User> findById(Long id) {
        return Optional.ofNullable(data.get(id));
    }

    public List<User> findAllByOrderByIdAsc() {
        return data.values().stream().sorted(Comparator.comparing(User::getId)).toList();
    }

    public void deleteById(Long id) {
        data.remove(id);
    }

    public Optional<User> findByEmail(String email) {
        return data.values().stream().filter(u -> u.getEmail().equals(email)).findFirst();
    }
}
