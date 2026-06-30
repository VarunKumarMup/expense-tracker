package com.example.expensetracker.controller;

import com.example.expensetracker.dto.CreateExpenseRequest;
import com.example.expensetracker.dto.ExpenseResponse;
import com.example.expensetracker.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The "front door" for expenses. Every method here maps a web request to a
 * service call. The controller does NO business logic — it only translates
 * between HTTP and Java, then hands off to the service.
 *
 * @RequestMapping("/api/expenses") means every endpoint below starts with that path.
 */
@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    /**
     * POST /api/expenses — submit a new expense.
     * @Valid triggers the validation rules on CreateExpenseRequest; if they fail,
     * Spring returns 400 and this method never runs.
     * @RequestBody means "read the JSON from the request body into this object".
     * 201 CREATED is the conventional status for "a new thing was created".
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@Valid @RequestBody CreateExpenseRequest request) {
        return expenseService.createExpense(request);
    }

    /** GET /api/expenses — list the logged-in user's own expenses. */
    @GetMapping
    public List<ExpenseResponse> list() {
        return expenseService.listExpenses();
    }

    /**
     * GET /api/expenses/pending — MANAGER ONLY: every expense awaiting a decision.
     * @PreAuthorize runs before the method; a non-manager token gets 403.
     */
    @GetMapping("/pending")
    @PreAuthorize("hasRole('MANAGER')")
    public List<ExpenseResponse> pending() {
        return expenseService.listPending();
    }

    /** POST /api/expenses/{id}/approve — MANAGER ONLY. */
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public ExpenseResponse approve(@PathVariable Long id) {
        return expenseService.decide(id, true);
    }

    /** POST /api/expenses/{id}/reject — MANAGER ONLY. */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public ExpenseResponse reject(@PathVariable Long id) {
        return expenseService.decide(id, false);
    }
}
