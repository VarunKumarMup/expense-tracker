package com.example.expensetracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * What an "expense" IS, in code. Each instance of this class is one expense;
 * thanks to @Entity, Spring/Hibernate turns this class into a database table
 * named "expenses", and each saved Expense becomes one row in that table.
 *
 * (We'll add an owner (which user submitted it) on Day 4, and a status
 *  PENDING/APPROVED/REJECTED for the approval workflow on Day 5.)
 */
@Entity                       // "This class maps to a database table."
@Table(name = "expenses")     // The table will be called "expenses".
@Getter                       // Lombok writes all the getId(), getAmount()... methods.
@Setter                       // Lombok writes all the setId(), setAmount()... methods.
@NoArgsConstructor            // JPA requires a no-argument constructor; Lombok writes it.
public class Expense {

    @Id                                              // This field is the primary key (unique row id).
    @GeneratedValue(strategy = GenerationType.IDENTITY) // The database assigns the id automatically (1, 2, 3...).
    private Long id;

    @Column(nullable = false)     // Maps to a NOT NULL column — every expense must have a description.
    private String description;

    @Column(nullable = false)
    private BigDecimal amount;    // Money uses BigDecimal, never double — doubles lose cents to rounding.

    @Column(nullable = false)
    private String category;      // e.g. "Travel", "Meals". We'll keep it a simple String for now.

    @CreationTimestamp                                       // Hibernate fills this in automatically on insert.
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
