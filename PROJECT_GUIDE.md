# Expense Tracker — Complete Project Guide

> A plain-English companion to the codebase. Read this to understand **what every piece is**,
> **why each decision was made**, **what problems came up and how they were solved**, and
> **how to deploy this to the cloud** yourself. Written for someone newer to backend development.

---

## Table of contents

1. [What this project is (the big picture)](#1-what-this-project-is-the-big-picture)
2. [The technology choices and why](#2-the-technology-choices-and-why)
3. [How the app is structured (architecture)](#3-how-the-app-is-structured-architecture)
4. [A tour of every folder and file](#4-a-tour-of-every-folder-and-file)
5. [The database](#5-the-database)
6. [The API (every endpoint)](#6-the-api-every-endpoint)
7. [Key concepts explained](#7-key-concepts-explained)
8. [Decisions & why they were made](#8-decisions--why-they-were-made)
9. [Problems we hit and how we fixed them](#9-problems-we-hit-and-how-we-fixed-them)
10. [Running it locally](#10-running-it-locally)
11. [Deploying to the cloud (step by step)](#11-deploying-to-the-cloud-step-by-step)
12. [Glossary](#12-glossary)

---

## 1. What this project is (the big picture)

This is the **backend** of an expense-approval app. A backend is the invisible engine that runs
on a server: it stores data and enforces rules, but has **no screens**. It talks to the outside
world over the internet using **HTTP requests** and speaks **JSON** (a simple text format for data).

What it does:
- An **employee** creates an account, logs in, and submits expenses (e.g. "$40 taxi").
- A **manager** logs in and approves or rejects those expenses.
- Rules are enforced: you can only see your own expenses, only managers can approve, and
  nobody can approve their own expense.

There is no website or mobile screen here — just the engine. You interact with it by sending
HTTP requests (with a tool like `curl`, Postman, or eventually a frontend app someone builds later).

**Why build this?** It's a portfolio project. This particular app is a classic because it
touches every skill a backend job interview asks about: a database, a web API, login/security,
user roles, and business rules.

---

## 2. The technology choices and why

| Technology | What it is | Why we chose it |
|-----------|-----------|-----------------|
| **Java 17** | The programming language | Extremely common in backend jobs. We used 17 (not 21) because it was already installed and Spring Boot 4 fully supports it — no reason to add friction. |
| **Spring Boot 4** | The framework that makes building a Java web app fast | The dominant Java backend framework. It wires everything together (web server, database access, security) so we write logic, not plumbing. |
| **PostgreSQL** | The database | A popular, free, powerful relational database. "Relational" = data lives in tables with rows and columns. |
| **Maven** | The build tool | Downloads libraries and compiles/packages the app. We use the "Maven wrapper" (`mvnw`) so you don't even have to install Maven — it downloads the right version itself. |
| **Spring Security** | The login/permissions system | Industry-standard way to lock down a Spring app and handle passwords and roles. |
| **JWT (jjwt library)** | The token system | Lets us do stateless login: log in once, get a token, show the token on every later request. |
| **BCrypt** | Password hashing | Scrambles passwords one-way so the real password is never stored, even in the database. |
| **Lombok** | Boilerplate reducer | Auto-generates repetitive code (getters/setters) so classes stay short. |
| **JUnit 5 + Mockito + AssertJ** | The testing tools | Write automated tests that check our rules still work. |

---

## 3. How the app is structured (architecture)

The app is organized in **layers**, each with one job. A request flows down through them and a
response flows back up. This separation is the single most important habit in backend code — it
keeps things testable and easy to change.

```
   HTTP request (JSON) comes in
            │
            ▼
   ┌───────────────────────────────────────────────┐
   │ JwtAuthenticationFilter                        │  ← runs FIRST on every request:
   │  reads the "Authorization: Bearer <token>"     │    "who is this caller?"
   │  header and tells Security who you are         │
   └───────────────────────────────────────────────┘
            │
            ▼
   ┌───────────────────────────────────────────────┐
   │ CONTROLLER  (the front door)                   │  ← receives the request, checks the
   │  e.g. ExpenseController                        │    input is valid, returns a response.
   └───────────────────────────────────────────────┘   NO business logic here.
            │
            ▼
   ┌───────────────────────────────────────────────┐
   │ SERVICE  (the brain)                           │  ← the actual rules:
   │  e.g. ExpenseService                           │    "can't approve your own expense", etc.
   └───────────────────────────────────────────────┘
            │
            ▼
   ┌───────────────────────────────────────────────┐
   │ REPOSITORY  (the filing clerk)                 │  ← reads/writes database rows.
   │  e.g. ExpenseRepository                         │    We write zero SQL; Spring generates it.
   └───────────────────────────────────────────────┘
            │
            ▼
         PostgreSQL database
```

**Supporting cast:**
- **Entities** — Java classes that map to database tables (`Expense`, `User`).
- **DTOs** (Data Transfer Objects) — the "envelopes" that define exactly what data comes in from a
  request and goes out in a response, so the database model never leaks to the outside world.
- **Config** — app-wide setup (security rules, error handling).

---

## 4. A tour of every folder and file

All Java code lives under `src/main/java/com/example/expensetracker/`.

### `ExpenseTrackerApplication.java`
The entry point. Its `main` method starts the whole app. `@SpringBootApplication` tells Spring to
scan the project and wire everything together.

### `controller/` — the front doors (handle HTTP)
- **`HealthController.java`** — `GET /api/health` returns `"OK"`. A trivial "is the app alive?" check.
- **`AuthController.java`** — `POST /api/auth/register` and `POST /api/auth/login`. The only two
  endpoints that don't require a token (you can't have a token before you log in).
- **`ExpenseController.java`** — all the expense endpoints: submit, list your own, and (managers only)
  list pending / approve / reject. `@PreAuthorize("hasRole('MANAGER')")` on the manager endpoints
  blocks non-managers automatically.

### `service/` — the brains (business logic)
- **`AuthService.java`** — registers users (hashing their password, saving them) and logs them in
  (checking the password, minting a token).
- **`JwtService.java`** — the "wristband machine": creates signed JWT tokens and verifies them.
- **`CustomUserDetailsService.java`** — the bridge between *our* `User` and Spring Security's idea of
  a user. Security calls it to look someone up by email.
- **`ExpenseService.java`** — the expense rules: create an expense owned by the logged-in user, list
  only *your* expenses, and the `decide()` method that approves/rejects with all the rule checks.

### `repository/` — the filing clerks (database access)
- **`UserRepository.java`** — `findByEmail`, `existsByEmail`. Spring reads these method *names* and
  writes the SQL for us.
- **`ExpenseRepository.java`** — `findByOwner`, `findByStatus`, plus built-in `save`/`findById`/etc.

### `entity/` — the shape of the data (map to tables)
- **`User.java`** — maps to the `users` table (id, email, password-hash, role).
- **`Expense.java`** — maps to the `expenses` table (id, description, amount, category, created_at,
  status, and an `owner` link to a `User`).
- **`Role.java`** — an enum with two values: `EMPLOYEE`, `MANAGER`.
- **`ExpenseStatus.java`** — an enum: `PENDING`, `APPROVED`, `REJECTED`.

### `dto/` — the request/response envelopes
- **`RegisterRequest` / `LoginRequest`** — what the client sends to register / log in (with validation).
- **`AuthResponse`** — what we send back after register/login: the token, email, and role.
- **`CreateExpenseRequest`** — what the client sends to submit an expense (with validation rules like
  "amount must be positive").
- **`ExpenseResponse`** — what we send back about an expense (id, amount, status, ownerEmail, etc.).

### `config/` — app-wide setup
- **`SecurityConfig.java`** — the security rulebook: which URLs are public vs. protected, how
  passwords are hashed (BCrypt), and clean 401/403 JSON responses.
- **`JwtAuthenticationFilter.java`** — runs on every request; if there's a valid token, it marks the
  request as authenticated.
- **`GlobalExceptionHandler.java`** — turns errors into clean JSON (e.g. a bad login → `401` with a
  helpful message, validation failures → `400` with a field-by-field list).

### Other important files
- **`src/main/resources/application.yml`** — configuration: the database connection, JWT settings, and
  server port. Values read from environment variables with local defaults (so no secrets are committed).
- **`pom.xml`** — the Maven file listing all dependencies (libraries) and how to build.
- **`src/test/java/.../ExpenseServiceTest.java`** — unit tests for the approval rules.
- **`mvnw` / `mvnw.cmd`** — the Maven wrapper scripts (run the build without installing Maven).
- **`README.md`** — the public-facing summary (what a recruiter reads first).

---

## 5. The database

Two tables. Spring/Hibernate created them automatically from the entity classes (via
`ddl-auto: update`), so we never wrote `CREATE TABLE` by hand.

### `users`
| Column | Type | Notes |
|--------|------|-------|
| `id` | bigint | primary key, auto-assigned |
| `email` | varchar | unique — no two accounts share an email |
| `password` | varchar | a BCrypt **hash**, never the real password |
| `role` | varchar | `EMPLOYEE` or `MANAGER` |

### `expenses`
| Column | Type | Notes |
|--------|------|-------|
| `id` | bigint | primary key, auto-assigned |
| `description` | varchar | required |
| `amount` | numeric(38,2) | money — exact decimal, 2 places (cents) |
| `category` | varchar | e.g. "Travel" |
| `created_at` | timestamp | auto-filled when the row is inserted |
| `status` | varchar | `PENDING` / `APPROVED` / `REJECTED`, default `PENDING` |
| `owner_id` | bigint | **foreign key** → `users.id` (which user submitted it) |

The `owner_id` foreign key is what makes "list your own expenses" possible: every expense is tied
to exactly one user.

---

## 6. The API (every endpoint)

| Method | Endpoint | Who can call it | What it does |
|--------|----------|-----------------|--------------|
| `GET` | `/api/health` | Anyone | Returns `OK` |
| `POST` | `/api/auth/register` | Anyone | Create an account → returns a token |
| `POST` | `/api/auth/login` | Anyone | Log in → returns a token |
| `POST` | `/api/expenses` | Any logged-in user | Submit an expense |
| `GET` | `/api/expenses` | Any logged-in user | List **your own** expenses |
| `GET` | `/api/expenses/pending` | Manager only | List all pending expenses |
| `POST` | `/api/expenses/{id}/approve` | Manager only | Approve an expense |
| `POST` | `/api/expenses/{id}/reject` | Manager only | Reject an expense |

**Error responses** (all clean JSON):
- `400` — invalid input (e.g. negative amount) — includes which field failed and why.
- `401` — no/invalid token, or wrong login.
- `403` — logged in but not allowed (wrong role, or approving your own expense).
- `409` — trying to decide an expense that's already settled.

---

## 7. Key concepts explained

### Entity → table ("ORM")
An **entity** is a Java class annotated with `@Entity`. Hibernate (bundled in Spring Data JPA)
turns it into a database table — class → table, field → column, object → row. The fancy term is
**ORM** (Object-Relational Mapping): mapping Java *objects* to relational *tables*.

### DTOs vs entities
We never send entities straight to clients. Instead we copy the needed fields into a **DTO** (a
plain record). This gives us control over exactly what enters and leaves the app — e.g. the client
can't set an expense's `id` or `status` on creation, and the `User`'s password hash never leaks out.

### JWT and the "token flow"
1. You log in once with email + password.
2. The server checks your password and hands back a **JWT** — a signed string like `eyJ...`.
3. On every later request you include `Authorization: Bearer <token>`.
4. A filter validates the token's signature and expiry and identifies you — no need to log in again.

A JWT has three parts (`header.payload.signature`). It's **signed, not encrypted** — anyone can read
it, but nobody can forge one without the secret key. This is called **stateless** auth because the
server stores no session; each request carries its own proof.

### Password hashing (BCrypt)
Passwords are run through **BCrypt**, a one-way scrambler. We store only the scrambled result. At
login, we scramble what you typed and compare. The original password is never recoverable, so a
database leak doesn't expose real passwords.

### Roles and authorization
Every user has a **role** (`EMPLOYEE` or `MANAGER`), stored as a Spring "authority" (`ROLE_MANAGER`).
Authorization happens at two levels:
- **Coarse** (are you a manager at all?) → declarative, one annotation: `@PreAuthorize("hasRole('MANAGER')")`.
- **Fine** (is this *your* expense? is it *still pending*?) → in the service, where the rules can see the
  actual data and be unit-tested.

### Validation
Annotations on the request DTOs (`@NotBlank`, `@Positive`, `@Email`) declare the rules. `@Valid` on
the controller triggers the check **before** any logic runs; failures return `400` automatically.

### The approval state machine
An expense's life cycle is a tiny "state machine": it starts `PENDING`, and a manager moves it to
`APPROVED` or `REJECTED` — both final. You can't skip states or re-decide a settled one.

### Tests and mocks
A **test** is a small program that automatically checks another piece of code does the right thing.
Our service tests use **mocks** — fake repositories we command to return whatever the test needs —
so we can test the *rules* in isolation, with no database. Each test follows **Arrange → Act →
Assert**: set up a situation, call the method, demand a specific outcome.

---

## 8. Decisions & why they were made

- **Java 17 instead of 21** — already installed, fully supported by Spring Boot 4. No benefit to
  adding another Java version. *Principle: least friction.*
- **Direct PostgreSQL instead of Docker** — on Windows, Docker Desktop is a heavier install (WSL2,
  gigabytes, a reboot). A direct Postgres install was the gentler path for local dev. (Docker is
  still a great option for *deployment* — see §11.)
- **`BigDecimal` for money, never `double`** — floating-point types lose precision on decimals
  (0.1 + 0.2 ≠ 0.3). Money must be exact, so we use `BigDecimal` → a `numeric` DB column.
- **DTOs at the boundary** — keeps the database model private and lets us validate inputs precisely.
- **Business rules in the service, not the controller** — the controller only handles HTTP; rules
  live where they can be tested and reused.
- **Environment variables for secrets** — the DB password and JWT secret read from env vars with
  local-dev defaults, so nothing secret is committed to git. Essential before pushing to GitHub or
  deploying.
- **One git commit per day/step** — the history reads like a diary of how the app was built, which
  is itself a signal of good habits to anyone browsing the repo.

---

## 9. Problems we hit and how we fixed them

These are real issues that came up — worth understanding because they're common.

### `403` instead of `401` on a bad login
When a wrong password threw an error, Spring's servlet did an internal "error re-dispatch," and
Spring Security re-inspected it and slapped a generic `403` on top, hiding our real message. **Fix:**
a `GlobalExceptionHandler` that *returns* a response directly (so there's no re-dispatch for Security
to interfere with), plus a custom authentication entry point that returns a clean `401`. This is a
famous Spring Security gotcha.

### Adding a required column to a table that already had rows
When we made `owner_id` required (`NOT NULL`), Postgres refused to add it to a table that already had
owner-less rows. Since those were throwaway test rows, we cleared the table first. Later, when adding
the `status` column, we avoided the problem entirely by giving the column a **database default**
(`@ColumnDefault("'PENDING'")`), so existing rows were auto-filled — no cleanup needed. *(In a real
app with real data, you'd use a migration tool like Flyway — see "future improvements".)*

### "Port 8080 was already in use"
A leftover copy of the app was still running and holding the network port, so a new copy couldn't
start. **Fix:** stop the old process first. *Lesson: only one program can use a given port at a time.*

### Harmless `LF will be replaced by CRLF` git warnings
Windows and Unix use different invisible "end of line" characters. Git just warns it's converting
them. It changes nothing about how the code works — safe to ignore.

---

## 10. Running it locally

**Prerequisites:** Java 17+, PostgreSQL running locally.

```powershell
# 1. Create the database (once), in psql:
#    CREATE DATABASE expense_tracker;

# 2. Run the app:
cd C:\Users\varun\Projects\expense-tracker
.\mvnw.cmd spring-boot:run

# 3. Check it's up (in a browser or another terminal):
#    http://localhost:8080/api/health   -> OK
```

**Run the tests:**
```powershell
.\mvnw.cmd test
```

**Build a runnable jar** (a single deployable file):
```powershell
.\mvnw.cmd clean package
# produces target\expense-tracker-0.0.1-SNAPSHOT.jar
# run it with:  java -jar target\expense-tracker-0.0.1-SNAPSHOT.jar
```

---

## 11. Deploying to the cloud (step by step)

"Deploying" means putting the app on a computer on the internet so anyone can reach it, instead of
just your laptop. You need three things:

1. **A place to run the app** (a cloud host).
2. **A cloud database** (a managed PostgreSQL — you can't use your laptop's Postgres from the internet).
3. **Configuration** (environment variables telling the app how to reach that database, plus a real
   JWT secret).

### 11.1 One code change you'll need first: the port

Cloud hosts tell your app which port to use via a `PORT` environment variable. Right now the app
hard-codes `8080`. Change `server.port` in `application.yml` so it uses the host's port if provided:

```yaml
server:
  port: ${PORT:8080}     # use the cloud's PORT, or 8080 locally
```

This is safe locally (still 8080) and required for most cloud hosts.

### 11.2 Choose a host (beginner-friendly options)

| Platform | Why consider it |
|----------|-----------------|
| **Railway** | Very beginner-friendly. Deploy straight from GitHub, add a Postgres database in one click. **Recommended for a first deploy.** |
| **Render** | Similar; free tier available (note: free apps "sleep" when idle and take a few seconds to wake). |
| **Fly.io** | Great free-ish tier, a bit more command-line oriented. |
| **AWS / Azure / GCP** | The "real" enterprise clouds. Far more powerful but much steeper learning curve. Save for later. |

The concepts below apply to all of them.

### 11.3 The universal steps

1. **Push your code to GitHub** (see the README / your notes for the exact commands). Cloud hosts
   deploy *from* your GitHub repo.

2. **Create a managed PostgreSQL database** on the platform. It will give you connection details —
   usually a host, port, database name, username, and password (sometimes bundled as a single URL
   like `postgresql://user:pass@host:5432/dbname`).

3. **Set environment variables** on the platform (this is why we externalized them!). The app reads:
   | Variable | Set it to |
   |----------|-----------|
   | `DB_URL` | `jdbc:postgresql://<host>:<port>/<dbname>` — note the `jdbc:` prefix (see the gotcha below) |
   | `DB_USERNAME` | the database username the platform gave you |
   | `DB_PASSWORD` | the database password the platform gave you |
   | `JWT_SECRET` | a **long random string you generate** (at least 32 characters). Never reuse the local default. |
   | `PORT` | usually set automatically by the platform — don't hard-code it |

   > **JDBC URL gotcha:** cloud databases often give you a URL starting with `postgresql://` that
   > *includes* the username and password. Java's JDBC needs the format
   > `jdbc:postgresql://<host>:<port>/<dbname>` **without** the username/password in it — you put
   > those in `DB_USERNAME` / `DB_PASSWORD` separately. So you may need to reshape the URL they give you.

4. **Tell the platform how to build and run the app.** Two common ways:
   - **Buildpacks / native Java support (easiest):** platforms like Railway/Render detect a Maven
     project and build it automatically. You may just set the start command to:
     `java -jar target/expense-tracker-0.0.1-SNAPSHOT.jar`
   - **A Dockerfile** (more control): add this file to the project root, and the platform builds and
     runs it:
     ```dockerfile
     # ---- build stage ----
     FROM eclipse-temurin:17-jdk AS build
     WORKDIR /app
     COPY . .
     RUN ./mvnw -q -DskipTests clean package

     # ---- run stage ----
     FROM eclipse-temurin:17-jre
     WORKDIR /app
     COPY --from=build /app/target/expense-tracker-0.0.1-SNAPSHOT.jar app.jar
     EXPOSE 8080
     ENTRYPOINT ["java", "-jar", "app.jar"]
     ```

5. **Deploy.** The platform builds the app, starts it, connects it to the database, and gives you a
   public URL like `https://expense-tracker.up.railway.app`. Test it:
   `https://<your-url>/api/health` should return `OK`.

### 11.4 Things to know / caveats

- **`ddl-auto: update` in production:** it works for a first deploy (auto-creates the tables), but
  it's not safe long-term because it changes your schema automatically. The "grown-up" solution is a
  **migration tool (Flyway or Liquibase)** that applies versioned, reviewed schema changes. Fine to
  leave as-is for a portfolio demo; mention Flyway as a "next step" in interviews.
- **The JWT secret must be strong and secret in production.** Generate a random one and set it only as
  an env var on the platform — never commit it.
- **Free tiers have limits:** free apps often "sleep" when idle (first request after is slow), and
  free databases may expire after a while or cap storage. Fine for a demo; read the platform's limits.
- **HTTPS:** reputable platforms give you `https://` automatically — good, since tokens should never
  travel over plain `http`.
- **You still can't do a few things from an AI assistant:** creating accounts, entering payment
  details, and clicking final "deploy/confirm" buttons are yours to do — but everything up to that is
  covered here.

### 11.5 A recommended first path (shortest route to "it's live")

1. Push to GitHub.
2. Make the `server.port: ${PORT:8080}` change above and commit it.
3. Sign up at **Railway**, "New Project → Deploy from GitHub repo", pick this repo.
4. In the same project, "New → Database → PostgreSQL".
5. In your app service's **Variables**, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (from the Railway
   Postgres connection info, reshaped to the `jdbc:` format), and a strong `JWT_SECRET`.
6. Redeploy, open the generated URL, hit `/api/health`. 🎉

---

## 12. Glossary

- **API** — the set of URLs (endpoints) the app exposes for others to call.
- **Endpoint** — one callable URL + method, e.g. `POST /api/expenses`.
- **HTTP** — the protocol web requests use. Methods: `GET` (read), `POST` (create), etc.
- **JSON** — a lightweight text format for data: `{"amount": 40, "category": "Travel"}`.
- **JDBC** — the Java standard for talking to a database.
- **JPA / Hibernate** — the tools that map Java objects to database tables (ORM).
- **JWT** — JSON Web Token; a signed token proving who you are.
- **BCrypt** — a one-way password-hashing algorithm.
- **DTO** — Data Transfer Object; a request/response envelope.
- **Entity** — a Java class that maps to a database table.
- **Repository** — an interface that reads/writes the database.
- **Bean** — any object Spring creates and manages for you.
- **Dependency injection** — Spring handing an object the other objects it needs (e.g. giving the
  service its repository) instead of the object creating them itself.
- **Foreign key** — a column pointing to a row in another table (e.g. `owner_id` → `users.id`).
- **Migration** — a versioned, reviewed change to the database schema (Flyway/Liquibase).
- **Environment variable** — a setting supplied by the environment (your machine or the cloud host),
  used to keep secrets out of the code.
- **Stateless** — the server keeps no memory between requests; each request carries its own proof (the token).
```
