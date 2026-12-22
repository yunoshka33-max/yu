package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.Project;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Project e where e.id = :id")
    Optional<Project> lockById(Long id);

    List<Project> findAllByOrderByIdAsc();
}
