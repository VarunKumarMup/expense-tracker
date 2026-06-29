package com.example.expensetracker.dto;

/**
 * What register/login send back: the token (the "wristband" the client must show
 * on every future request), plus who they are.
 */
public record AuthResponse(
        String token,
        String email,
        String role
) {
}
