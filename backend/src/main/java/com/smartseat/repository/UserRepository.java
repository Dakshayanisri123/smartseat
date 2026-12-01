package com.smartseat.repository;

import com.smartseat.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByRollNumber(String rollNumber);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRollNumber(String rollNumber);
}
