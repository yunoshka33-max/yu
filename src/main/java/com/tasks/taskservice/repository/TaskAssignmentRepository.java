package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.TaskAssignment;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from TaskAssignment e where e.id = :id")
    Optional<TaskAssignment> lockById(Long id);

    List<TaskAssignment> findAllByOrderByIdAsc();
    List<TaskAssignment> findByUserIdOrderByIdAsc(Long userId);
}
