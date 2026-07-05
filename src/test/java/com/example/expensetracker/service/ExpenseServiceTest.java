package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseResponse;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseStatus;
import com.example.expensetracker.entity.Role;
import com.example.expensetracker.entity.User;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for ExpenseService's approval rules.
 *
 * These are FAST tests: no database, no web server, no Spring. Instead we give the
 * service FAKE repositories ("mocks") that we program to return whatever the test
 * needs. That lets us test the business logic in complete isolation.
 *
 * Every test follows the same three-step shape:
 *   ARRANGE - set up the situation (who's logged in, what expense exists)
 *   ACT     - call the method under test
 *   ASSERT  - check that what happened is what we expected
 */
@ExtendWith(MockitoExtension.class)   // lets Mockito create the @Mock / @InjectMocks below
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;   // a fake database of expenses

    @Mock
    private UserRepository userRepository;         // a fake database of users

    @InjectMocks
    private ExpenseService expenseService;         // the REAL service, wired to the fakes above

    private User manager;

    @BeforeEach
    void setUp() {
        // Pretend "carol" (a manager, id=1) is the logged-in user for each test.
        manager = user(1L, "carol@corp.com", Role.MANAGER);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("carol@corp.com", null));
        // When the service asks "who is carol?", the fake user repo returns her.
        when(userRepository.findByEmail("carol@corp.com")).thenReturn(Optional.of(manager));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();  // don't let one test's login leak into the next
    }

    @Test
    void managerApprovingSomeoneElsesPendingExpense_marksItApproved() {
        // ARRANGE: a PENDING expense that belongs to Alice, not to the manager.
        User alice = user(2L, "alice@corp.com", Role.EMPLOYEE);
        Expense expense = pendingExpense(3L, alice);
        when(expenseRepository.findById(3L)).thenReturn(Optional.of(expense));
        // Make save() just return whatever it was given (like a real save would).
        when(expenseRepository.save(any(Expense.class))).thenAnswer(call -> call.getArgument(0));

        // ACT: the manager approves it.
        ExpenseResponse result = expenseService.decide(3L, true);

        // ASSERT: it is now APPROVED.
        assertThat(result.status()).isEqualTo("APPROVED");
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.APPROVED);
    }

    @Test
    void managerRejectingSomeoneElsesPendingExpense_marksItRejected() {
        // ARRANGE: a PENDING expense owned by Bob (not the manager).
        User bob = user(2L, "bob@corp.com", Role.EMPLOYEE);
        Expense expense = pendingExpense(4L, bob);
        when(expenseRepository.findById(4L)).thenReturn(Optional.of(expense));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(call -> call.getArgument(0));

        // ACT: the manager REJECTS it (second argument false = reject).
        ExpenseResponse result = expenseService.decide(4L, false);

        // ASSERT: it is now REJECTED.
        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.REJECTED);
    }

    @Test
    void decidingYourOwnExpense_isForbidden() {
        // ARRANGE: a PENDING expense owned by the manager herself.
        Expense ownExpense = pendingExpense(5L, manager);
        when(expenseRepository.findById(5L)).thenReturn(Optional.of(ownExpense));

        // ACT + ASSERT: attempting to decide it throws a 403, and nothing is saved.
        assertThatThrownBy(() -> expenseService.decide(5L, true))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("your own");

        verify(expenseRepository, never()).save(any());  // the expense must NOT change
    }

    @Test
    void decidingAnAlreadySettledExpense_isRejectedAsConflict() {
        // ARRANGE: someone else's expense that has ALREADY been approved.
        User alice = user(2L, "alice@corp.com", Role.EMPLOYEE);
        Expense expense = pendingExpense(3L, alice);
        expense.setStatus(ExpenseStatus.APPROVED);
        when(expenseRepository.findById(3L)).thenReturn(Optional.of(expense));

        // ACT + ASSERT: trying to decide it again throws a 409, and nothing is saved.
        assertThatThrownBy(() -> expenseService.decide(3L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already");

        verify(expenseRepository, never()).save(any());
    }

    // --- small helpers to build test data ---

    private User user(Long id, String email, Role role) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setPassword("hashed");
        u.setRole(role);
        return u;
    }

    private Expense pendingExpense(Long id, User owner) {
        Expense e = new Expense();
        e.setId(id);
        e.setDescription("Taxi to airport");
        e.setAmount(new BigDecimal("40.00"));
        e.setCategory("Travel");
        e.setOwner(owner);
        e.setStatus(ExpenseStatus.PENDING);
        return e;
    }
}
