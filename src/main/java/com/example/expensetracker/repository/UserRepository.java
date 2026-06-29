package com.example.expensetracker.repository;

import com.example.expensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Filing clerk for users. Spring Data JPA reads the method NAMES below and writes
 * the matching SQL automatically:
 *   findByEmail   -> SELECT * FROM users WHERE email = ?
 *   existsByEmail -> SELECT count(*) > 0 FROM users WHERE email = ?
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
