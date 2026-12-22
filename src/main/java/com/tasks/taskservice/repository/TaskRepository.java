package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.Task;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface TaskRepository extends JpaRepository<Task, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Task e where e.id = :id")
    Optional<Task> lockById(Long id);

    List<Task> findAllByOrderByIdAsc();
    List<Task> findByProjectIdOrderByIdAsc(Long projectId);
}
