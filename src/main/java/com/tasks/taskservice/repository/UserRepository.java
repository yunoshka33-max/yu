package com.tasks.taskservice.repository;

import com.tasks.taskservice.model.User;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface UserRepository extends JpaRepository<User, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from User e where e.id = :id")
    Optional<User> lockById(Long id);

    List<User> findAllByOrderByIdAsc();
    Optional<User> findByEmail(String email);
}
