package com.example.expensetracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * The INCOMING envelope: exactly the data a client must send to submit an expense.
 * This is a Java "record" — a short way to declare a simple data holder.
 *
 * The annotations are the VALIDATION rules. When the controller marks this @Valid,
 * Spring checks them BEFORE any of our code runs. If a rule fails, the request is
 * rejected with HTTP 400 and the request never reaches the service or database.
 *
 * Notice there is no id and no createdAt here — the client doesn't get to set those;
 * the database and Hibernate fill them in.
 */
public record CreateExpenseRequest(

        @NotBlank(message = "description is required")
        String description,

        @NotNull(message = "amount is required")
        @Positive(message = "amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "category is required")
        String category
) {
}
