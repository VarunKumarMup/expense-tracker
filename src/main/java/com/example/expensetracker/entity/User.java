package com.example.expensetracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A person who can log in. Maps to the "users" table.
 * ("users" with an s, because USER is a reserved word in PostgreSQL.)
 *
 * The password stored here is NEVER the plain text — it's a one-way BCrypt hash,
 * so even if the database leaked, the real passwords couldn't be read back.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)   // unique: no two accounts with the same email
    private String email;

    @Column(nullable = false)
    private String password;                    // BCrypt hash, not plain text

    @Enumerated(EnumType.STRING)                // store the role as text ("EMPLOYEE"), not a number
    @Column(nullable = false)
    private Role role;
}
