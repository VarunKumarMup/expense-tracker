/*
 * All the frontend logic in one file. The flow mirrors how any API client works:
 *
 *   1. Log in / register  ->  the API returns a JWT token
 *   2. Keep the token     ->  we store it in localStorage so a refresh keeps you logged in
 *   3. Every API call     ->  send the token in the "Authorization: Bearer ..." header
 *
 * No framework — just fetch() and small render functions.
 */

// ---------- tiny helpers ----------

const $ = (id) => document.getElementById(id);

/** What we remember between page loads (the "session"). */
const session = {
    get token() { return localStorage.getItem("token"); },
    get email() { return localStorage.getItem("email"); },
    get role()  { return localStorage.getItem("role"); },
    save({ token, email, role }) {
        localStorage.setItem("token", token);
        localStorage.setItem("email", email);
        localStorage.setItem("role", role);
    },
    clear() { localStorage.clear(); },
};

/**
 * One wrapper around fetch() for every API call.
 * It attaches the token, sends/reads JSON, and turns error responses
 * (our GlobalExceptionHandler's JSON) into thrown Errors with a readable message.
 */
async function api(path, options = {}) {
    const headers = { "Content-Type": "application/json" };
    if (session.token) headers["Authorization"] = "Bearer " + session.token;

    const response = await fetch(path, { ...options, headers });

    if (response.status === 401 && session.token) {
        // Token expired or invalid -> back to the login screen.
        session.clear();
        showAuthScreen();
        throw new Error("Session expired — please log in again.");
    }

    const body = await response.json().catch(() => null);

    if (!response.ok) {
        // Validation errors come back as a field->message map; others as {error: "..."}.
        let message = "Request failed (" + response.status + ")";
        if (body) {
            if (body.error) message = body.error;
            else if (typeof body === "object") message = Object.values(body).join("; ");
        }
        throw new Error(message);
    }
    return body;
}

function showError(id, message) {
    const el = $(id);
    el.textContent = message;
    el.classList.remove("hidden");
}

function clearError(id) { $(id).classList.add("hidden"); }

// ---------- screens ----------

function showAuthScreen() {
    $("auth-screen").classList.remove("hidden");
    $("dashboard").classList.add("hidden");
    $("user-box").classList.add("hidden");
}

function showDashboard() {
    $("auth-screen").classList.add("hidden");
    $("dashboard").classList.remove("hidden");
    $("user-box").classList.remove("hidden");
    $("user-label").textContent = session.email + " (" + session.role + ")";

    const isManager = session.role === "MANAGER";
    $("manager-panel").classList.toggle("hidden", !isManager);

    loadMyExpenses();
    if (isManager) loadPending();
}

// ---------- rendering ----------

function statusBadge(status) {
    return '<span class="status status-' + status + '">' + status + "</span>";
}

/** Escape user-entered text before putting it in HTML (prevents script injection). */
function esc(text) {
    const div = document.createElement("div");
    div.textContent = text;
    return div.innerHTML;
}

function expenseTable(expenses, { withOwner = false, withActions = false } = {}) {
    if (expenses.length === 0) return '<p class="empty">Nothing here yet.</p>';

    let html = "<table><tr><th>Description</th><th>Amount</th><th>Category</th>";
    if (withOwner) html += "<th>Submitted by</th>";
    html += "<th>Status</th>";
    if (withActions) html += "<th></th>";
    html += "</tr>";

    for (const e of expenses) {
        html += "<tr><td>" + esc(e.description) + "</td>" +
                "<td>$" + Number(e.amount).toFixed(2) + "</td>" +
                "<td>" + esc(e.category) + "</td>";
        if (withOwner) html += "<td>" + esc(e.ownerEmail) + "</td>";
        html += "<td>" + statusBadge(e.status) + "</td>";
        if (withActions) {
            html += '<td><button class="btn-approve" data-id="' + e.id + '" data-action="approve">Approve</button>' +
                    '<button class="btn-reject" data-id="' + e.id + '" data-action="reject">Reject</button></td>';
        }
        html += "</tr>";
    }
    return html + "</table>";
}

async function loadMyExpenses() {
    try {
        const expenses = await api("/api/expenses");
        $("my-expenses").innerHTML = expenseTable(expenses);
    } catch (err) {
        $("my-expenses").innerHTML = '<p class="error">' + esc(err.message) + "</p>";
    }
}

async function loadPending() {
    try {
        const expenses = await api("/api/expenses/pending");
        $("pending-expenses").innerHTML = expenseTable(expenses, { withOwner: true, withActions: true });
    } catch (err) {
        $("pending-expenses").innerHTML = '<p class="error">' + esc(err.message) + "</p>";
    }
}

// ---------- events ----------

// Auth tabs: switch between the login and register forms.
$("tab-login").addEventListener("click", () => {
    $("tab-login").classList.add("active");
    $("tab-register").classList.remove("active");
    $("login-form").classList.remove("hidden");
    $("register-form").classList.add("hidden");
    clearError("auth-error");
});

$("tab-register").addEventListener("click", () => {
    $("tab-register").classList.add("active");
    $("tab-login").classList.remove("active");
    $("register-form").classList.remove("hidden");
    $("login-form").classList.add("hidden");
    clearError("auth-error");
});

$("login-form").addEventListener("submit", async (event) => {
    event.preventDefault(); // stop the browser's default full-page reload
    clearError("auth-error");
    try {
        const auth = await api("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({
                email: $("login-email").value,
                password: $("login-password").value,
            }),
        });
        session.save(auth);
        showDashboard();
    } catch (err) {
        showError("auth-error", err.message);
    }
});

$("register-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    clearError("auth-error");
    try {
        const auth = await api("/api/auth/register", {
            method: "POST",
            body: JSON.stringify({
                email: $("register-email").value,
                password: $("register-password").value,
                role: $("register-role").value,
            }),
        });
        session.save(auth);
        showDashboard();
    } catch (err) {
        showError("auth-error", err.message);
    }
});

$("expense-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    clearError("expense-error");
    try {
        await api("/api/expenses", {
            method: "POST",
            body: JSON.stringify({
                description: $("expense-description").value,
                amount: $("expense-amount").value,
                category: $("expense-category").value,
            }),
        });
        event.target.reset(); // clear the form for the next entry
        loadMyExpenses();
        if (session.role === "MANAGER") loadPending(); // a manager's own expense shows up there too
    } catch (err) {
        showError("expense-error", err.message);
    }
});

// Approve/Reject clicks — one listener on the whole panel ("event delegation"),
// because the buttons are re-created every time the table re-renders.
$("pending-expenses").addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    try {
        await api("/api/expenses/" + button.dataset.id + "/" + button.dataset.action, { method: "POST" });
        loadPending();
        loadMyExpenses(); // in case the decided expense was the manager's own view
    } catch (err) {
        $("pending-expenses").insertAdjacentHTML("afterbegin", '<p class="error">' + esc(err.message) + "</p>");
    }
});

$("logout-btn").addEventListener("click", () => {
    session.clear();
    showAuthScreen();
});

// ---------- start ----------

// If a token is still in localStorage from last time, skip the login screen.
if (session.token) showDashboard();
else showAuthScreen();
