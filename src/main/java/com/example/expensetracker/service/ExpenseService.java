package com.example.expensetracker.service;

import com.example.expensetracker.dto.CreateExpenseRequest;
import com.example.expensetracker.dto.ExpenseResponse;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.repository.ExpenseRepository;
import org.springframework.stereotype.Service;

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

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    /** Turn an incoming request into a saved expense, and return the saved result. */
    public ExpenseResponse createExpense(CreateExpenseRequest request) {
        Expense expense = new Expense();
        expense.setDescription(request.description());
        expense.setAmount(request.amount());
        expense.setCategory(request.category());

        Expense saved = expenseRepository.save(expense); // INSERT happens here; saved now has an id + createdAt
        return ExpenseResponse.from(saved);
    }

    /** List every expense. (On Day 4, this becomes "list the CURRENT user's expenses".) */
    public List<ExpenseResponse> listExpenses() {
        return expenseRepository.findAll()
                .stream()
                .map(ExpenseResponse::from)
                .toList();
    }
}
