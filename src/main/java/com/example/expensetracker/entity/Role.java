package com.example.expensetracker.entity;

/**
 * The two kinds of user in the system.
 * EMPLOYEE submits expenses; MANAGER will approve/reject them (Day 5).
 * Spring Security will see these as authorities "ROLE_EMPLOYEE" / "ROLE_MANAGER".
 */
public enum Role {
    EMPLOYEE,
    MANAGER
}
