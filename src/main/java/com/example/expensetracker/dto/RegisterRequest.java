package com.example.expensetracker.dto;

import com.example.expensetracker.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The "create an account" envelope.
 * NOTE: letting the client pick their own role is fine for a learning project so we
 * can easily create a MANAGER to test with. In a real app you would NOT let anyone
 * register themselves as a manager.
 */
public record RegisterRequest(

        @NotBlank(message = "email is required")
        @Email(message = "must be a valid email")
        String email,

        @NotBlank(message = "password is required")
        @Size(min = 6, message = "password must be at least 6 characters")
        String password,

        @NotNull(message = "role is required (EMPLOYEE or MANAGER)")
        Role role
) {
}
