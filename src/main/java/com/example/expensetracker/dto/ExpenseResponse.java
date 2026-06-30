package com.example.expensetracker.dto;

import com.example.expensetracker.entity.Expense;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * The OUTGOING envelope: exactly what we send back to the client about an expense.
 * Keeping a separate response DTO (instead of returning the Expense entity directly)
 * means we control precisely what leaves the app — a good habit that matters more
 * once entities hold sensitive fields.
 *
 * The from(...) helper turns a saved Expense entity into this response shape.
 */
public record ExpenseResponse(
        Long id,
        String description,
        BigDecimal amount,
        String category,
        String status,
        LocalDateTime createdAt,
        String ownerEmail
) {
    public static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getDescription(),
                expense.getAmount(),
                expense.getCategory(),
                expense.getStatus().name(),
                expense.getCreatedAt(),
                expense.getOwner().getEmail()
        );
    }
}
