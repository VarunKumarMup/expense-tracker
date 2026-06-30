package com.example.expensetracker.service;

import com.example.expensetracker.dto.CreateExpenseRequest;
import com.example.expensetracker.dto.ExpenseResponse;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseStatus;
import com.example.expensetracker.entity.User;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * The "brain". Business logic lives here. For Day 3 the logic is simple:
 * build an Expense from the request, save it, and convert results to responses.
 * (Days 4-5 will add real rules: who owns an expense, who may approve it.)
 *
 * The repository is provided via the constructor ("constructor injection") —
 * Spring sees ExpenseService needs an ExpenseRepository and hands one in automatically.
 */
@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;

    public ExpenseService(ExpenseRepository expenseRepository, UserRepository userRepository) {
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
    }

    /** Turn an incoming request into a saved expense OWNED BY the logged-in user. */
    public ExpenseResponse createExpense(CreateExpenseRequest request) {
        Expense expense = new Expense();
        expense.setDescription(request.description());
        expense.setAmount(request.amount());
        expense.setCategory(request.category());
        expense.setOwner(currentUser());                 // stamp it with whoever is logged in
        expense.setStatus(ExpenseStatus.PENDING);        // every new expense starts PENDING

        Expense saved = expenseRepository.save(expense); // INSERT happens here; saved now has an id + createdAt
        return ExpenseResponse.from(saved);
    }

    /** List only the CURRENT user's expenses — not everyone's. */
    public List<ExpenseResponse> listExpenses() {
        return expenseRepository.findByOwner(currentUser())
                .stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    /** Manager view: every expense still waiting for a decision. */
    public List<ExpenseResponse> listPending() {
        return expenseRepository.findByStatus(ExpenseStatus.PENDING)
                .stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    /**
     * A manager approves (approve=true) or rejects (approve=false) one expense.
     * Enforces the business rules:
     *   - the expense must exist
     *   - you may NOT decide your own expense
     *   - it must still be PENDING (can't re-decide a settled one)
     * (That only a MANAGER can call this is enforced at the controller with @PreAuthorize.)
     */
    public ExpenseResponse decide(Long expenseId, boolean approve) {
        User manager = currentUser();

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));

        if (expense.getOwner().getId().equals(manager.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot decide your own expense");
        }

        if (expense.getStatus() != ExpenseStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Expense is already " + expense.getStatus());
        }

        expense.setStatus(approve ? ExpenseStatus.APPROVED : ExpenseStatus.REJECTED);
        return ExpenseResponse.from(expenseRepository.save(expense));
    }

    /**
     * Look up the User behind the current request. The JWT filter already put the
     * logged-in user's email into the SecurityContext; we use it to load the full User.
     */
    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated"));
    }
}
