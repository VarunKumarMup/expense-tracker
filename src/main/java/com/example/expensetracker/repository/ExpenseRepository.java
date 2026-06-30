package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseStatus;
import com.example.expensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * The "filing clerk" for expenses. By extending JpaRepository, Spring Data JPA
 * automatically gives us ready-made methods at runtime — save(), findById(),
 * findAll(), delete()... — WITHOUT us writing any SQL or any implementation.
 *
 * JpaRepository<Expense, Long> means: "manage Expense rows, whose id type is Long."
 */
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /** All expenses owned by one user. Spring writes: WHERE owner_id = ? */
    List<Expense> findByOwner(User owner);

    /** All expenses in a given status — used by managers to see what's PENDING. */
    List<Expense> findByStatus(ExpenseStatus status);
}
