package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * The "filing clerk" for expenses. By extending JpaRepository, Spring Data JPA
 * automatically gives us ready-made methods at runtime — save(), findById(),
 * findAll(), delete()... — WITHOUT us writing any SQL or any implementation.
 *
 * JpaRepository<Expense, Long> means: "manage Expense rows, whose id type is Long."
 */
public interface ExpenseRepository extends JpaRepository<Expense, Long> {
}
