package com.example.expensetracker.entity;

/**
 * The life cycle of an expense.
 * Every new expense starts PENDING. A manager moves it to APPROVED or REJECTED.
 * Once it's not PENDING anymore, it's settled and can't be decided again.
 */
public enum ExpenseStatus {
    PENDING,
    APPROVED,
    REJECTED
}
