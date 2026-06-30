package com.example.expensetracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * What an "expense" IS, in code. Each instance of this class is one expense;
 * thanks to @Entity, Spring/Hibernate turns this class into a database table
 * named "expenses", and each saved Expense becomes one row in that table.
 *
 * (Status PENDING/APPROVED/REJECTED for the approval workflow comes on Day 5.)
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

    /**
     * Where this expense is in its life cycle. @ColumnDefault('PENDING') puts a
     * DEFAULT on the database column, so this column can be added to a table that
     * already has rows (they get backfilled to PENDING) without any manual cleanup.
     */
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'PENDING'")
    @Column(nullable = false)
    private ExpenseStatus status;

    /**
     * Which user submitted this expense. @ManyToOne = "many expenses belong to one user."
     * This creates an owner_id column that is a foreign key into the users table.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;
}
