package com.example.expensetracker.dto;

import jakarta.validation.constraints.NotBlank;

/** The "log me in" envelope. */
public record LoginRequest(

        @NotBlank(message = "email is required")
        String email,

        @NotBlank(message = "password is required")
        String password
) {
}
