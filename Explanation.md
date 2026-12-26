# ApplyFlow — Complete Project Explanation

---

## 1. The Folder Structure

```
C:\Users\shiva\Apply Flow\
│
├── pom.xml                               ← Maven config: dependencies, Java version, build plugins
├── .gitignore                            ← files Git should never track (target/, .env, etc.)
├── README.md                             ← setup instructions for anyone cloning the project
├── Explanation.md                        ← this file
│
├── src\
│   ├── main\
│   │   ├── java\com\applyflow\
│   │   │   │
│   │   │   ├── ApplyFlowApplication.java          ← entry point, starts everything
│   │   │   │
│   │   │   ├── config\
│   │   │   │   ├── PasswordEncoderConfig.java     ← BCrypt bean, separated to avoid circular dependency
│   │   │   │   └── SecurityConfig.java            ← Spring Security rules, CORS, session management
│   │   │   │
│   │   │   ├── entity\                            ← each class maps to one DB table
│   │   │   │   ├── JobApplication.java            ← "applications" table
│   │   │   │   ├── ApplicationStatus.java         ← enum: SAVED, APPLIED, ASSESSMENT, INTERVIEW, OFFER, REJECTED, WITHDRAWN
│   │   │   │   ├── User.java                      ← "users" table
│   │   │   │   ├── Company.java                   ← "companies" table
│   │   │   │   ├── ResumeVersion.java             ← "resume_versions" table
│   │   │   │   ├── Reminder.java                  ← "reminders" table
│   │   │   │   └── NotificationLog.java           ← "notification_logs" table
│   │   │   │
│   │   │   ├── dto\                               ← data shapes for API requests and responses
│   │   │   │   ├── ApplicationRequest.java        ← incoming JSON for create/update
│   │   │   │   ├── ApplicationResponse.java       ← outgoing JSON for an application
│   │   │   │   ├── AuthDtos.java                  ← RegisterRequest, LoginRequest, UserResponse
│   │   │   │   └── StatsDto.java                  ← dashboard stats response
│   │   │   │
│   │   │   ├── repository\                        ← database access layer
│   │   │   │   ├── JobApplicationRepository.java  ← queries for applications
│   │   │   │   ├── UserRepository.java            ← findByEmail, existsByEmail
│   │   │   │   ├── ReminderRepository.java        ← findDueReminders, tryLock, cancelPending
│   │   │   │   └── NotificationLogRepository.java ← saves delivery attempt records
│   │   │   │
│   │   │   ├── service\                           ← business logic layer
│   │   │   │   ├── JobApplicationService.java     ← CRUD, ownership check, reminder scheduling
│   │   │   │   ├── UserService.java               ← register, loadUserByUsername
│   │   │   │   ├── StatusTransitionValidator.java ← enforces legal status changes
│   │   │   │   ├── ReminderService.java           ← scheduler + retry + locking
│   │   │   │   ├── EmailService.java              ← wraps JavaMailSender, toggleable
│   │   │   │   └── StatsService.java              ← aggregates counts for dashboard
│   │   │   │
│   │   │   ├── controller\                        ← HTTP layer, one class per resource
│   │   │   │   ├── JobApplicationController.java  ← /api/v1/applications
│   │   │   │   ├── AuthController.java            ← /api/v1/auth
│   │   │   │   └── StatsController.java           ← /api/v1/stats
│   │   │   │
│   │   │   └── exception\
│   │   │       ├── ResourceNotFoundException.java          ← thrown when an entity isn't found (→ 404)
│   │   │       ├── InvalidStatusTransitionException.java   ← thrown for illegal status changes (→ 409)
│   │   │       └── GlobalExceptionHandler.java            ← converts every exception to consistent JSON
│   │   │
│   │   └── resources\
│   │       ├── application.yml                    ← port, DB URL, mail config, Flyway settings
│   │       └── db\migration\
│   │           ├── V1__init_applications.sql      ← creates the applications table + 2 indexes
│   │           └── V2__relational_schema.sql      ← users, companies, resume_versions, reminders,
│   │                                                 notification_logs, FK columns on applications,
│   │                                                 CHECK constraint, 5 more indexes
│   │
│   └── test\
│       ├── java\com\applyflow\
│       │   ├── service\
│       │   │   ├── JobApplicationServiceTest.java      ← 9 unit tests (Mockito)
│       │   │   ├── StatusTransitionValidatorTest.java  ← 31 unit tests (every valid + invalid transition)
│       │   │   └── ReminderServiceTest.java            ← 9 unit tests (scheduler + retry logic)
│       │   └── repository\
│       │       ├── JobApplicationRepositoryTest.java   ← 6 integration tests (@DataJpaTest + H2)
│       │       └── ReminderRepositoryTest.java         ← repository tests for findDueReminders, tryLock
│       └── resources\
│           └── application.yml                    ← H2 in-memory DB, Flyway disabled, mail disabled
│
├── frontend\                                      ← React app (Vite + Tailwind CSS v4)
│   ├── package.json
│   └── src\
│       ├── api.js                                 ← Axios instance, baseURL=/api/v1, withCredentials
│       ├── App.jsx                                ← route definitions
│       ├── main.jsx                               ← React entry point
│       ├── index.css / App.css                    ← global styles
│       ├── context\
│       │   └── AuthContext.jsx                    ← global auth state, login/logout/register functions
│       ├── components\
│       │   ├── Navbar.jsx                         ← top nav, shows username, logout button
│       │   └── ProtectedRoute.jsx                 ← redirects to /login if not authenticated
│       └── pages\
│           ├── Login.jsx                          ← login form
│           ├── Register.jsx                       ← registration form
│           ├── Dashboard.jsx                      ← stats cards, monthly bar chart, upcoming deadlines
│           ├── Applications.jsx                   ← paginated table, search, filter, CSV export button
│           └── ApplicationForm.jsx                ← create / edit / delete form
│
└── target\                                        ← compiled .class files (auto-generated, never edit)
```

---

## 2. Tech Terms Explained

### Maven
Maven is the build tool for Java. Its config file is `pom.xml` — think of it as a shopping list. When you run `mvn compile` or `spring-boot:run`, Maven reads that list, downloads the matching jars from the internet into `C:\Users\shiva\.m2`, and builds your project. The `.m2` folder is a local cache — once downloaded, jars are reused instantly on every subsequent build. The `<parent>` block in `pom.xml` points to Spring Boot's parent POM, which manages the versions of all Spring libraries so you don't have to specify each one individually.

### Spring Boot
A framework that eliminates the boilerplate of building Java web apps. Without it, you'd manually configure a web server, a JSON serializer, a database connection pool, and more. Spring Boot does all of that through "auto-configuration" — it looks at which jars are on the classpath and sets things up automatically. When you run `spring-boot:run`, it starts an embedded Tomcat server inside your JVM process. No separate server installation needed.

### `@SpringBootApplication`
One annotation that does three things:
- `@EnableAutoConfiguration` — activates auto-configuration
- `@ComponentScan` — scans every class under `com.applyflow` and registers the ones marked `@Service`, `@RestController`, `@Repository`, `@Component`, etc.
- `@SpringBootConfiguration` — marks this as the configuration root

`@EnableScheduling` was added alongside it in Milestone 5. Without it, any `@Scheduled` method is silently ignored.

### PostgreSQL
A relational database. Data is stored in tables with typed columns, enforced constraints, and relationships between tables. Your installation stores data at `C:\Program Files\PostgreSQL\19\data`. The app talks to it on `localhost:5432`. It runs as a Windows service so it starts automatically on boot.

### JDBC Driver
JDBC (Java Database Connectivity) is Java's standard interface for talking to databases. The PostgreSQL JDBC driver is the bridge — it translates Java API calls into PostgreSQL's wire protocol. It's listed in `pom.xml` with `<scope>runtime</scope>` because the code never references it directly; Hibernate uses it internally.

### JPA and Hibernate
JPA (Jakarta Persistence API) is a specification: a contract for how Java classes map to database tables. Hibernate is the most popular implementation of that contract. Together they let you write annotated Java classes instead of raw SQL for most operations. `repository.save(app)` has Hibernate generate and execute the INSERT. `repository.findById(1L)` has Hibernate generate a SELECT.

### Flyway
A database migration tool. The problem: your Java entity classes and your database schema must match, but databases can't be rewritten from scratch every time you add a column — that would destroy all data. Flyway solves this by applying SQL scripts in order, once each. It tracks which scripts have run in a `flyway_schema_history` table. On startup:
- If V1 hasn't been applied → run it, record it
- If V1 is already recorded → skip it
- If V2 hasn't been applied → run it, record it

You have two migrations:
- `V1__init_applications.sql` — `applications` table, 2 indexes
- `V2__relational_schema.sql` — `users`, `companies`, `resume_versions`, `reminders`, `notification_logs`, FK columns on `applications`, CHECK constraint on status, 5 more indexes

Future changes go into `V3__...sql`, `V4__...sql` and so on. Never edit a migration that has already been applied — Flyway checksums each file and will refuse to start if one has changed.

### `ddl-auto: validate`
A Hibernate setting. On startup, Hibernate checks that every `@Entity` class has a matching table with matching columns. If anything is out of sync it crashes immediately with a clear error. We use `validate` because Flyway owns the schema. The alternative `ddl-auto: create` would drop and recreate tables on every restart, wiping all data.

### REST API
REST (Representational State Transfer) is a style for designing HTTP APIs. Every resource has a URL (`/api/v1/applications`), and HTTP methods describe the action: `POST` creates, `GET` reads, `PUT` replaces, `PATCH` partially updates, `DELETE` removes. The `v1` in the path is a version prefix — if you ever need to break the API contract, you can create `/api/v2` and existing clients still work on v1.

### `@RestController`
Marks a class as a Spring component that handles HTTP requests. Every method's return value is automatically serialized to JSON and written to the HTTP response body. Combining `@RestController` with `@RequestMapping("/api/v1/applications")` means all methods inside that class are relative to that path.

### `@Service` and Dependency Injection
`@Service` marks a class as a Spring-managed component containing business logic. Spring creates one instance of it at startup. When `JobApplicationController` declares `JobApplicationService service` in its constructor, Spring automatically provides that pre-built instance. This is Dependency Injection — components declare what they need, and Spring wires them together. You never call `new JobApplicationService()` directly.

### DTO (Data Transfer Object)
DTOs are classes that carry data between layers. The API receives `ApplicationRequest` and returns `ApplicationResponse`. Neither is the `JobApplication` entity. This separation matters because:
- The entity has internal fields (like `version`, `password_hash`) that must never be sent to clients
- The request shape can differ from the storage shape
- Validation annotations belong on the request DTO, not the entity

`ApplicationResponse.from(app)` is the conversion — it picks only the fields that clients should see.

### Java `record`
A Java 16+ feature that creates an immutable data-carrying class. `public record ApplicationRequest(String companyName, ...)` auto-generates: a constructor, getters (`companyName()` not `getCompanyName()`), `equals()`, `hashCode()`, and `toString()`. Perfect for DTOs.

### `@Valid` and Bean Validation
When a controller method has `@Valid @RequestBody ApplicationRequest request`, Spring runs the validation annotations (`@NotBlank`, `@Size`, `@NotNull`) on the incoming JSON before the method body executes. If validation fails, Spring throws `MethodArgumentNotValidException`, which `GlobalExceptionHandler` catches and returns as a readable JSON error listing every field that failed.

### `@Transactional`
A database transaction is a group of operations that all succeed or all fail together. `@Transactional` on a service method tells Spring to open a transaction before the method starts and commit it when the method returns normally. If the method throws any exception, Spring rolls back every DB change made inside it — no partial state. `@Transactional(readOnly = true)` on read methods lets the database skip locking overhead for a small performance gain.

### `@Version` (Optimistic Locking)
The `version` column in `JobApplication` is managed by Hibernate. The problem it solves: two users load application ID 1 (both see version=0), both edit it, both save. Without locking, the second save silently overwrites the first person's changes. With `@Version`, when the second save runs, Hibernate does `UPDATE ... WHERE id=1 AND version=0`. But version is now 1 (the first save incremented it), so 0 rows match and Hibernate throws `OptimisticLockException` instead of silently losing data.

### `@PrePersist` and `@PreUpdate`
JPA lifecycle callbacks. `@PrePersist` runs just before a new row is INSERTed — sets `createdAt` and `updatedAt` to now. `@PreUpdate` runs just before an UPDATE — sets `updatedAt` to now. This keeps timestamps accurate automatically without SQL triggers.

### Spring Security
A framework that handles authentication and authorization. In ApplyFlow it works like this:
1. Every HTTP request passes through the Spring Security filter chain
2. The filter reads the session cookie, looks up the session in memory, loads the associated user
3. If the endpoint requires authentication and no valid session exists → returns 401
4. If a valid session exists → the user object is available as `Principal` in controller methods
5. All `/api/v1/auth/**` endpoints are explicitly permitted without authentication (register and login must be reachable before logging in)

### BCrypt Password Hashing
Passwords are never stored in plain text. BCrypt is a one-way hashing algorithm — it converts a password into an irreversible hash. When a user registers, the password is hashed and the hash is stored. When they log in, BCrypt hashes the submitted password and compares the result to the stored hash. Even if someone steals the database, they cannot recover the original passwords. BCrypt is deliberately slow (configurable cost factor), making brute-force attacks impractical.

### Why `PasswordEncoderConfig` is a separate class
If `PasswordEncoder` were defined as a `@Bean` inside `SecurityConfig`, Spring would create a circular dependency:
- `SecurityConfig` needs `UserService`
- `UserService` needs `PasswordEncoder`
- `PasswordEncoder` is defined in `SecurityConfig`

Spring can't build any of them because each depends on the other. Extracting the `PasswordEncoder` bean into its own `@Configuration` class breaks the cycle.

### CORS
When your React app on `http://localhost:5173` calls your backend on `http://localhost:8081`, the browser blocks it by default — that's the same-origin policy. CORS (Cross-Origin Resource Sharing) is a mechanism where the server declares which origins it trusts. `SecurityConfig.corsConfigurationSource()` tells the backend: accept requests from `localhost:5173`, allow these HTTP methods, and allow credentials (session cookies). Without this, the React app would get a browser error on every API call.

### Session Cookies
After login, the backend creates a server-side session and sends the browser a `JSESSIONID` cookie. The browser sends that cookie with every subsequent request. The backend looks up the session ID and finds the associated user. This is simpler than JWT tokens for server-rendered or same-domain apps, and the token is never accessible to JavaScript (HTTP-only cookie), which prevents XSS attacks from stealing it.

### Pageable and `Page<T>`
Pagination splits results into pages instead of returning everything at once. `Pageable` carries three values: page number, page size, and sort instructions. The client requests `GET /api/v1/applications?page=0&size=20`. The response `Page<ApplicationResponse>` includes the items for that page plus metadata: `totalElements`, `totalPages`, `first`, `last`. The frontend uses this metadata to decide whether to show a "next page" button.

### StatusTransitionValidator
A `@Component` that enforces the application lifecycle. The allowed transitions are defined in a `Map<ApplicationStatus, Set<ApplicationStatus>>`:
```
SAVED       → APPLIED, WITHDRAWN
APPLIED     → ASSESSMENT, INTERVIEW, OFFER, REJECTED, WITHDRAWN
ASSESSMENT  → INTERVIEW, OFFER, REJECTED, WITHDRAWN
INTERVIEW   → OFFER, REJECTED, WITHDRAWN
OFFER       → WITHDRAWN
REJECTED    → (nothing — terminal)
WITHDRAWN   → (nothing — terminal)
```
Attempting any other transition throws `InvalidStatusTransitionException` (409 Conflict). When status changes to OFFER, REJECTED, or WITHDRAWN, `shouldCancelPendingReminders()` returns true and all PENDING reminders for that application are cancelled in bulk.

### `@Scheduled` and `@EnableScheduling`
`@Scheduled(fixedDelay = 60_000)` on `processDueReminders()` tells Spring to call that method every 60 seconds (after the previous call completes). `@EnableScheduling` on `ApplyFlowApplication` activates the scheduling infrastructure — without it, `@Scheduled` annotations are silently ignored. The scheduler runs on a background thread inside the same JVM process as the web server.

### ReminderService — How Locking Works
The `tryLock` method does an atomic UPDATE:
```sql
UPDATE reminders
SET status = 'PROCESSING', locked_until = :lockExpiry, attempts = attempts + 1
WHERE id = :id AND (locked_until IS NULL OR locked_until < :now)
```
This returns the number of rows updated — 0 or 1. If another thread already set `locked_until` to 5 minutes from now, the WHERE clause matches 0 rows, the method returns 0, and the current thread skips that reminder. This prevents two threads from ever processing the same reminder. The `locked_until` column also acts as a crash recovery mechanism: if a thread claims a reminder but the server crashes before marking it SENT, the lock expires in 5 minutes and another run will pick it up.

### Exponential Backoff
When an email fails to send, the reminder isn't retried immediately. The next attempt is scheduled further and further away:
- Attempt 1 fails → retry in 5 minutes
- Attempt 2 fails → retry in 10 minutes
- Attempt 3 fails → retry in 20 minutes
- Attempt 3 is the max → status set to FAILED permanently

This prevents hammering a struggling SMTP server and gives it time to recover.

### EmailService — The `enabled` Flag
`app.mail.enabled=false` in `application.yml` means the `send()` method just logs the email content instead of making an SMTP call. This is intentional: the entire project works and all reminders are "processed" in development without needing a real email account. Set `MAIL_ENABLED=true` and supply real SMTP credentials in environment variables to send actual emails.

### NotificationLog
Every reminder processing attempt — success or failure — creates a `NotificationLog` row. This gives you a complete audit trail: when each email was attempted, whether it succeeded, and what error occurred on failure. The two static factory methods `NotificationLog.success(reminder)` and `NotificationLog.failure(reminder, errorMessage)` make construction clean and self-documenting.

### StatsService — Native Query
The monthly breakdown query uses `nativeQuery = true` because JPQL (Hibernate's object-oriented query language) doesn't have a `TO_CHAR()` function (that's PostgreSQL-specific SQL). Native queries let you write raw SQL when you need database-specific features. The tradeoff: native queries only work with PostgreSQL, not H2, so this endpoint isn't tested at the repository level.

### GlobalExceptionHandler and `@RestControllerAdvice`
Instead of wrapping every service method in try-catch, `@RestControllerAdvice` registers a global handler. When any exception propagates out of any controller method, Spring routes it here. Every client gets the same JSON error format:
```json
{
  "timestamp": "2026-12-23T16:00:00Z",
  "status": 404,
  "error": "Application 99 not found"
}
```

### CSV Export
`GET /api/v1/applications/export.csv` streams a CSV file directly from the backend. The browser sends the session cookie automatically (it's a plain link, not an Axios call), Spring writes the CSV bytes to the response with `Content-Type: text/csv` and `Content-Disposition: attachment; filename=applications.csv`, and the browser triggers a file download. Values containing commas or quotes are wrapped in double-quotes with internal quotes escaped — proper RFC 4180 CSV.

---

## 3. How the Database Was Created

**Step 1 — PostgreSQL 19 installed itself**
The installer created a Windows service (`postgresql-x64-19`) that starts on boot, the data directory at `C:\Program Files\PostgreSQL\19\data`, and the default superuser account `postgres` with the password you set (`root`).

**Step 2 — `applyflow_db` created via psql**
```powershell
$env:PGPASSWORD = "root"
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -c "CREATE DATABASE applyflow_db;"
```
`PGPASSWORD` passes the password non-interactively. `-U postgres` connects as the superuser. `-c` runs a single SQL command and exits.

**Step 3 — Flyway applied V1 and V2 on first startup**
When `spring-boot:run` ran for the first time, Flyway connected to `applyflow_db`, saw the `flyway_schema_history` table didn't exist, created it, then ran V1 and V2 in order. V1 made the `applications` table. V2 made `users`, `companies`, `resume_versions`, `reminders`, `notification_logs`, added FK columns to `applications`, added a CHECK constraint on `status`, and created 5 indexes.

**To inspect the database:**
```powershell
$env:PGPASSWORD = "root"
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -d applyflow_db
```
Then inside psql:
```sql
-- see all tables
\dt

-- check Flyway migration history
SELECT version, description, installed_on FROM flyway_schema_history;

-- your data
SELECT id, name, email FROM users;
SELECT id, company_name, job_title, status, deadline FROM applications;
SELECT id, reminder_type, status, scheduled_at, attempts FROM reminders;
SELECT id, delivery_status, attempted_at FROM notification_logs;

-- exit
\q
```

---

## 4. How a Request Flows Through the Code

### Creating an application (POST /api/v1/applications)

```
React frontend
      │
      │  HTTP POST /api/v1/applications
      │  Headers: Cookie: JSESSIONID=abc123
      │  Body: { "companyName": "Google", "jobTitle": "SWE", ... }
      ▼
Spring Security filter chain
  - reads JSESSIONID cookie
  - looks up the session, finds the authenticated User
  - injects User as Principal into the request context
  - endpoint requires auth → passes through
      │
      ▼
JobApplicationController.create(request, principal)
  - @Valid triggers validation on ApplicationRequest
  - all fields pass → method body executes
  - calls service.create(request, principal.getName())
      │
      ▼
JobApplicationService.create(request, "user@email.com")
  - @Transactional opens a DB transaction
  - userService.getUserEntityByEmail("user@email.com") → SELECT from users
  - new JobApplication(), applyFields(), app.setUser(user)
  - repository.save(app)
      │   → @PrePersist fires: sets createdAt and updatedAt
      │   → Hibernate generates INSERT INTO applications (...)
      │   → PostgreSQL returns the generated id
  - reminderService.scheduleReminder(app)
      │   → if deadline is set and > 24h away → INSERT INTO reminders
  - transaction commits
      │
      ▼
ApplicationResponse.from(app)
  - copies only the safe fields into the response record
      │
      ▼
Spring serializes to JSON, returns HTTP 201 Created
      │
      ▼
React receives { "id": 1, "companyName": "Google", ... }
```

### Reminder processing (background, every 60 seconds)

```
@Scheduled(fixedDelay = 60_000) fires on background thread
      │
      ▼
ReminderService.processDueReminders()
  - SELECT * FROM reminders
    WHERE status = 'PENDING'
    AND next_attempt_at <= now
    AND (locked_until IS NULL OR locked_until < now)
    LIMIT 50
      │
      ▼
For each due reminder:
      │
      ▼
  reminderRepository.tryLock(id, now, now + 5 min)
    → UPDATE reminders SET status='PROCESSING', locked_until=... 
      WHERE id=? AND (locked_until IS NULL OR locked_until < now)
    → returns 0 if another thread already locked it → skip this reminder
    → returns 1 if lock was acquired → continue
      │
      ▼
  emailService.send(user.email, subject, body)
    → if MAIL_ENABLED=false: just logs, returns
    → if MAIL_ENABLED=true: connects to SMTP server, sends email
      │
      ├── Success:
      │     reminder.status = "SENT", sentAt = now, lockedUntil = null
      │     notificationLogRepository.save(NotificationLog.success(reminder))
      │
      └── Failure:
            notificationLogRepository.save(NotificationLog.failure(reminder, error))
            if attempts < 3:
              nextAttemptAt = now + (2^(attempts-1) * 5 minutes)
              lockedUntil = null  ← releases the lock so it can be retried
            if attempts >= 3:
              reminder.status = "FAILED"
```

---

## 5. Milestone-by-Milestone: What Was Built

### ✅ Milestone 1 — Applications CRUD API
**Committed:** `3768bbf`

What was built:
- PostgreSQL database `applyflow_db` created
- Flyway migration `V1__init_applications.sql` — `applications` table with all columns, 2 indexes
- `JobApplication` entity with `@Version` optimistic locking and `@PrePersist`/`@PreUpdate` timestamps
- `ApplicationStatus` enum (SAVED, APPLIED, ASSESSMENT, INTERVIEW, OFFER, REJECTED, WITHDRAWN)
- `JobApplicationRepository` extending `JpaRepository` with one custom query: `findByStatus`
- `ApplicationRequest` record with `@NotBlank`, `@Size`, `@NotNull` validation
- `ApplicationResponse` record with a static `from()` factory method
- `JobApplicationService` — create, list (paginated + filtered), getById, update, updateStatus, delete
- `JobApplicationController` — POST, GET (list), GET (single), PUT, PATCH (status), DELETE
- `ResourceNotFoundException` → 404
- `GlobalExceptionHandler` — consistent JSON errors for 404, 400 (validation), bad enum values

Result: `POST /api/v1/applications` saves a row to PostgreSQL. `GET /api/v1/applications` returns it.

---

### ✅ Milestone 2 — Relational Schema + Business Rules
**Committed:** `efe3611`

What was built:
- Flyway migration `V2__relational_schema.sql`:
  - New tables: `users`, `companies`, `resume_versions`, `reminders`, `notification_logs`
  - `applications` got FK columns: `user_id`, `company_id`, `resume_version_id`
  - CHECK constraint on `applications.status`
  - 5 new indexes for user-scoped queries and reminder lookups
- New entities: `User`, `Company`, `ResumeVersion`, `Reminder`, `NotificationLog`
- `UserRepository` — `findByEmail`, `existsByEmail`
- `ReminderRepository` — `findDueReminders`, `tryLock`, `cancelPendingRemindersForApplication`
- `StatusTransitionValidator` — a `Map` of allowed transitions; `validate()` throws `InvalidStatusTransitionException` on illegal moves; `shouldCancelPendingReminders()` returns true for OFFER/REJECTED/WITHDRAWN
- `InvalidStatusTransitionException` → 409 Conflict
- `JobApplicationService` updated to call `statusTransitionValidator.validate()` on status changes and cancel pending reminders on terminal statuses
- Search by company name + job title, filter by status — all scoped to a user ID

Result: Relational data model is complete. Status rules are enforced at the service layer.

---

### ✅ Milestone 3 — Authentication and Security
**Committed:** `bce36fb`

What was built:
- `User` entity with `name`, `email`, `passwordHash`
- `UserService` implements Spring Security's `UserDetailsService` — `loadUserByUsername(email)` is called by the framework on every login attempt
- `AuthController`:
  - `POST /api/v1/auth/register` — hashes password with BCrypt, saves user, returns `UserResponse`
  - `POST /api/v1/auth/login` — authenticates via `AuthenticationManager`, saves security context to HTTP session
  - `POST /api/v1/auth/logout` — invalidates the session
  - `GET /api/v1/auth/me` — returns current user info from `Principal`
- `SecurityConfig`:
  - CORS configured for `http://localhost:5173`
  - `/api/v1/auth/**` is public, everything else requires authentication
  - Unauthenticated requests return 401 (not a redirect to a login page)
  - `SessionCreationPolicy.IF_REQUIRED` — session created on login, reused on subsequent requests
- `PasswordEncoderConfig` — BCrypt bean extracted to break the circular dependency
- Every application endpoint now takes `Principal principal` and scopes all queries to `principal.getName()` → the logged-in user's email

Result: Multiple users can register and log in. Each user sees only their own applications.

---

### ✅ Milestone 4 — React Frontend
**Committed:** `bce36fb`

What was built:
- Vite + React 19 + Tailwind CSS v4 project in `frontend/`
- `vite.config.js` proxy: requests to `/api` forwarded to `http://localhost:8081` (avoids CORS during dev)
- `api.js` — Axios instance with `baseURL: '/api/v1'` and `withCredentials: true` (sends `JSESSIONID` cookie)
- `AuthContext.jsx` — calls `GET /auth/me` on mount to restore session across page refreshes. Provides `login()`, `logout()`, `register()` to all child components.
- `ProtectedRoute.jsx` — renders children if user is authenticated, redirects to `/login` otherwise
- `Navbar.jsx` — shows logged-in user's name and a logout button
- `Login.jsx` / `Register.jsx` — forms with error display
- `Dashboard.jsx` — status count cards, monthly bar chart (pure CSS), upcoming deadlines list, status breakdown bar
- `Applications.jsx` — paginated table, search input, status filter dropdown, CSV export link
- `ApplicationForm.jsx` — single form used for both create and edit, with delete button

To run:
```
cd "C:\Users\shiva\Apply Flow\frontend"
npm install
npm run dev
```
Opens at `http://localhost:5173`.

---

### ✅ Milestone 5 — Email Reminders + Scheduler + Stats
**Code written, NOT yet committed (sitting in working directory)**

What was built:
- `EmailService.java` — wraps `JavaMailSender`. When `MAIL_ENABLED=false`, logs the email instead of sending. Flip to `true` with real SMTP env vars for actual delivery.
- `ReminderService.java`:
  - `scheduleReminder(app)` — called on every application create/update. Creates one PENDING reminder 24h before the deadline. Guards: skips if deadline is null, already past, or a PENDING reminder already exists.
  - `processDueReminders()` — `@Scheduled(fixedDelay = 60_000)`. Fetches due reminders in batches of 50, atomically locks each one with `tryLock`, sends the email, records the result. Exponential backoff on failure (5→10→20 min), max 3 attempts, then FAILED.
- `NotificationLog.java` entity with `success()` and `failure()` static factories
- `NotificationLogRepository.java`
- `StatsService.java` — counts by status (all 7 always present, defaulting to 0) + monthly counts using native PostgreSQL `TO_CHAR` query
- `StatsDto.java` — record with `total`, `byStatus`, `byMonth`
- `StatsController.java` — `GET /api/v1/stats`
- `Dashboard.jsx` and `Applications.jsx` updated to use the stats API and CSV export
- `application.yml` updated with mail config (host, port, username, password, from, enabled flag)
- `@EnableScheduling` added to `ApplyFlowApplication`
- 9 unit tests in `ReminderServiceTest.java` covering: schedule creation, duplicate guard, past-deadline skip, successful send, lock contention, retry backoff, max attempts, missing user email
- `ReminderRepositoryTest.java` for `findDueReminders` and `tryLock`

**Commit this now:**
```
cd "C:\Users\shiva\Apply Flow"
git add .
git commit -m "feat: milestone 5 - reminder scheduler, email service, stats API, CSV export"
```

---

## 6. Test Structure (55 tests)

| File | Type | Count | What it tests |
|---|---|---|---|
| `StatusTransitionValidatorTest` | Unit (Mockito) | 31 | Every valid and invalid status transition |
| `JobApplicationServiceTest` | Unit (Mockito) | 9 | Service CRUD, ownership, reminder cancellation |
| `ReminderServiceTest` | Unit (Mockito) | 9 | Scheduler: create, deduplicate, lock, retry, backoff |
| `JobApplicationRepositoryTest` | Integration (@DataJpaTest + H2) | 6 | Repository queries against in-memory DB |
| `ReminderRepositoryTest` | Integration (@DataJpaTest + H2) | ? | findDueReminders, tryLock behavior |

**How to run:**
```
set JAVA_HOME=C:\Program Files\Java\jdk-21
C:\Users\shiva\tools\apache-maven-3.9.9\bin\mvn.cmd test
```
Tests use H2 (configured in `src/test/resources/application.yml`) with `ddl-auto: create-drop` and Flyway disabled — Hibernate builds the schema from entity classes instead.

**`@ExtendWith(MockitoExtension.class)`** — unit tests. `@Mock` creates fakes. `@InjectMocks` builds the real class and injects the fakes. No database, no Spring context, runs in milliseconds.

**`@DataJpaTest`** — integration tests. Spins up only the JPA layer against H2. Tests actual SQL query behavior.

---

## 7. The Commands

### Start the backend
```powershell
cd "C:\Users\shiva\Apply Flow"
set JAVA_HOME=C:\Program Files\Java\jdk-21
set DB_PASSWORD=root
C:\Users\shiva\tools\apache-maven-3.9.9\bin\mvn.cmd spring-boot:run
```
Backend runs on `http://localhost:8081`.

### Start the frontend
```powershell
cd "C:\Users\shiva\Apply Flow\frontend"
npm run dev
```
Frontend runs on `http://localhost:5173`. Vite proxies `/api` to `localhost:8081`.

### Run all tests
```powershell
cd "C:\Users\shiva\Apply Flow"
set JAVA_HOME=C:\Program Files\Java\jdk-21
C:\Users\shiva\tools\apache-maven-3.9.9\bin\mvn.cmd test
```

### Git commit workflow
```
git add .
git commit -m "feat: description of what you built"
git push origin main
```

### Inspect the database
```powershell
$env:PGPASSWORD = "root"
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -d applyflow_db
```
Useful SQL once inside:
```sql
\dt                                                      -- list all tables
SELECT version, description FROM flyway_schema_history; -- migration history
SELECT id, name, email FROM users;
SELECT id, company_name, status, deadline FROM applications WHERE user_id = 1;
SELECT id, status, scheduled_at, attempts FROM reminders;
SELECT id, delivery_status, error_message FROM notification_logs;
\q                                                       -- exit
```

---

## 8. Environment Variables

| Variable | Default in application.yml | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/applyflow_db` | Database connection string |
| `DB_USER` | `postgres` | Database username |
| `DB_PASSWORD` | `root` | Database password |
| `MAIL_HOST` | `smtp.gmail.com` | SMTP server hostname |
| `MAIL_PORT` | `587` | SMTP port (587 = STARTTLS) |
| `MAIL_USER` | _(empty)_ | SMTP account username |
| `MAIL_PASS` | _(empty)_ | SMTP account password |
| `MAIL_FROM` | `noreply@applyflow.com` | From address in sent emails |
| `MAIL_ENABLED` | `false` | Set to `true` to send real emails |

The `:defaultValue` syntax in `${VAR:default}` means: use the environment variable if set, otherwise use the default. So `${DB_PASSWORD:root}` reads `DB_PASSWORD` from the environment and falls back to `root` if it isn't set.

---

## 9. Full API Reference

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | No | Create account |
| POST | `/api/v1/auth/login` | No | Login, receive session cookie |
| POST | `/api/v1/auth/logout` | Yes | Invalidate session |
| GET | `/api/v1/auth/me` | Yes | Current user info |
| POST | `/api/v1/applications` | Yes | Create application, schedules reminder if deadline set |
| GET | `/api/v1/applications` | Yes | Paginated list (`?status=&search=&page=&size=`) |
| GET | `/api/v1/applications/{id}` | Yes | Single application (own only) |
| PUT | `/api/v1/applications/{id}` | Yes | Full update (own only) |
| PATCH | `/api/v1/applications/{id}/status` | Yes | Status change, enforces transition rules |
| DELETE | `/api/v1/applications/{id}` | Yes | Delete (own only) |
| GET | `/api/v1/applications/export.csv` | Yes | Download all applications as CSV |
| GET | `/api/v1/stats` | Yes | Total count, by-status map, monthly counts |

---

## 10. What's Next — Remaining Implementation Plan

---

### 🔲 Milestone 6 — Concurrent Workers (ThreadPoolExecutor + FOR UPDATE SKIP LOCKED)

**What to build:**

The current scheduler runs on a single Spring-managed thread. If 100 reminders are due at the same time, they process one by one. Milestone 6 replaces this with a real thread pool.

**Backend changes:**

1. Add a `ThreadPoolExecutor` bean in a new `WorkerConfig.java`:
   ```java
   @Bean
   public ExecutorService reminderExecutor() {
       return new ThreadPoolExecutor(
           5, 5, 0L, TimeUnit.MILLISECONDS,
           new LinkedBlockingQueue<>(100)
       );
   }
   ```
   5 worker threads can send 5 different emails simultaneously.

2. Change `ReminderRepository.findDueReminders()` to use PostgreSQL's `FOR UPDATE SKIP LOCKED`:
   ```sql
   SELECT r FROM Reminder r
   WHERE r.status = 'PENDING'
   AND r.nextAttemptAt <= :now
   ORDER BY r.nextAttemptAt ASC
   LIMIT 20
   -- with FOR UPDATE SKIP LOCKED
   ```
   `FOR UPDATE` locks the rows so no other transaction can read them. `SKIP LOCKED` means other workers skip over locked rows and move on to the next available one instead of waiting. This is the professional pattern for concurrent job processing from a shared database.

3. Change `ReminderService.processDueReminders()`:
   - Claim a batch of reminders inside one transaction using `FOR UPDATE SKIP LOCKED`
   - Submit each claimed reminder to `reminderExecutor` as a `Callable`
   - Each worker thread processes its reminder independently

4. Add a recovery job that runs every 10 minutes:
   - Finds reminders where `status = 'PROCESSING'` and `locked_until < now`
   - These are reminders whose worker crashed before marking them done
   - Resets them to `status = 'PENDING'` so they get picked up again

**New file:** `WorkerConfig.java`, update `ReminderService.java`, update `ReminderRepository.java`

**What to explain in interviews:** "Five workers process reminders concurrently using a thread pool. `FOR UPDATE SKIP LOCKED` in PostgreSQL ensures no two workers ever pick the same reminder — the database handles the coordination. If a worker crashes mid-processing, the lease expires and the reminder is automatically requeued."

---

### 🔲 Milestone 7 — Integration Tests + Full Test Coverage

**What to build:**

1. `@SpringBootTest` integration tests that start the full application and test real HTTP calls:
   - Register a user, log in, create an application, verify it appears in list
   - Verify another user cannot access the first user's application (ownership enforcement)
   - Verify invalid status transitions return 409

2. `@WebMvcTest` slice tests for controllers:
   - Test that unauthenticated requests return 401
   - Test validation failures return 400 with correct field errors
   - Test the CSV export returns `Content-Type: text/csv`

3. Scheduler integration test:
   - Insert a due reminder directly into H2
   - Call `processDueReminders()` directly
   - Verify the reminder status becomes SENT and a NotificationLog row is created
   - Verify calling it twice doesn't double-send (idempotency)

4. Fix `ReminderRepositoryTest` — `FOR UPDATE SKIP LOCKED` doesn't work in H2, so the test must either use a PostgreSQL test container (`@Testcontainers`) or test a simplified version without the locking clause.

**New files:** `ApplicationIntegrationTest.java`, `AuthControllerTest.java`, `SchedulerIntegrationTest.java`

---

### 🔲 Milestone 8 — Docker + Docker Compose

**What to build:**

1. `backend/Dockerfile` — multi-stage build:
   ```dockerfile
   # Stage 1: compile
   FROM eclipse-temurin:21-jdk AS build
   WORKDIR /app
   COPY pom.xml .
   COPY src ./src
   RUN mvn -B -DskipTests package

   # Stage 2: run (smaller image, no JDK)
   FROM eclipse-temurin:21-jre
   COPY --from=build /app/target/applyflow-*.jar app.jar
   ENTRYPOINT ["java", "-jar", "app.jar"]
   ```

2. `frontend/Dockerfile` — build React, serve with Nginx:
   ```dockerfile
   FROM node:22-alpine AS build
   WORKDIR /app
   COPY package*.json ./
   RUN npm ci
   COPY . .
   RUN npm run build

   FROM nginx:alpine
   COPY --from=build /app/dist /usr/share/nginx/html
   COPY nginx.conf /etc/nginx/conf.d/default.conf
   ```

3. `docker-compose.yml` — three services:
   ```yaml
   services:
     db:
       image: postgres:19
       environment:
         POSTGRES_DB: applyflow_db
         POSTGRES_PASSWORD: root
     
     mailpit:
       image: axllent/mailpit
       ports:
         - "8025:8025"   # web UI to view captured emails
         - "1025:1025"   # SMTP port
     
     backend:
       build: .
       environment:
         DB_URL: jdbc:postgresql://db:5432/applyflow_db
         MAIL_HOST: mailpit
         MAIL_PORT: 1025
         MAIL_ENABLED: true
       depends_on: [db, mailpit]
     
     frontend:
       build: ./frontend
       ports:
         - "80:80"
       depends_on: [backend]
   ```

4. `nginx.conf` — proxies `/api` to the backend container, serves React for all other routes

5. GitHub Actions CI workflow (`.github/workflows/ci.yml`):
   - Triggers on every push to `main`
   - Runs `mvn test` to verify all tests pass
   - Builds Docker images to verify they compile

**Result:** `docker compose up` starts everything. Someone clones the repo, runs one command, and the full app is running.

---

### 🔲 Milestone 9 — Status History + Polish + Real Users

**What to build:**

1. Status history table — `V3__status_history.sql`:
   ```sql
   CREATE TABLE application_status_history (
       id BIGSERIAL PRIMARY KEY,
       application_id BIGINT NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
       from_status VARCHAR(40),
       to_status VARCHAR(40) NOT NULL,
       changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
   );
   ```
   Every time an application's status changes, write a history row. Users can see a full timeline: "Applied Jan 2 → Assessment Jan 8 → Interview Jan 15 → Offer Jan 20."

2. `GET /api/v1/applications/{id}/history` — returns the status timeline for one application

3. Frontend `ApplicationForm.jsx` updated to show the history timeline below the edit form

4. Reminder preferences — let users configure how many days before a deadline to receive a reminder (1 day, 3 days, 7 days) instead of hardcoded 24 hours

5. Follow-up reminders — a second reminder type. After applying to a company, schedule a follow-up reminder for 7 days later: "It's been a week since you applied to Google. Consider following up."

6. Real user testing — share the app with 3–5 classmates during their placement season. Collect feedback, fix actual bugs, note real usage numbers for your resume.

---

### Milestone Summary

| # | Milestone | Status | Key CS concept |
|---|---|---|---|
| 1 | Applications CRUD, Flyway, PostgreSQL | ✅ Done | REST, JPA, SQL |
| 2 | Relational schema, status transitions | ✅ Done | Foreign keys, state machines |
| 3 | Spring Security, login, ownership | ✅ Done | Auth, BCrypt, sessions |
| 4 | React frontend | ✅ Done | Frontend, Axios, React Context |
| 5 | Scheduler, email, stats, CSV | ✅ Code done, needs commit | Scheduling, SMTP, locking |
| 6 | Thread pool, FOR UPDATE SKIP LOCKED | 🔲 Next | Concurrency, OS threads |
| 7 | Integration tests, full coverage | 🔲 | Testing strategy |
| 8 | Docker, docker-compose, CI/CD | 🔲 | Containers, deployment |
| 9 | Status history, follow-ups, real users | 🔲 | Product polish |

---

## 11. Interview Answers This Project Gives You

**OS — Why did you use multiple threads?**
Multiple reminders are independent — sending one email doesn't affect another. A thread pool of 5 workers processes 5 reminders simultaneously instead of waiting for each one to finish before starting the next. The database coordinates which worker owns which reminder through row-level locking.

**DBMS — Why `FOR UPDATE SKIP LOCKED`?**
When multiple workers query for due reminders at the same time, without locking they'd all fetch the same rows and send the same emails multiple times. `FOR UPDATE` locks the rows within the transaction. `SKIP LOCKED` tells other workers to skip those rows and claim the next unlocked ones. This distributes work without duplicates.

**DBMS — Why do you have indexes?**
The scheduler runs every 60 seconds and queries: "find PENDING reminders whose next_attempt_at is in the past." Without `idx_reminders_due ON reminders(status, next_attempt_at)`, PostgreSQL would scan every row in the table. The index lets it jump directly to the matching rows.

**CN — How does email delivery work?**
The backend connects to an SMTP server over TCP (port 587 with STARTTLS). It sends the recipient address, subject, and body using the SMTP protocol. The SMTP server then routes the email to the recipient's mail server using DNS MX records. The frontend communicates with the backend over HTTP (REST + JSON). In production that would be HTTPS with TLS.

**Java — Why an interface for `NotificationService`?**
The current implementation sends email. A future implementation might send an in-app notification, SMS, or push notification. By coding to an interface, `ReminderService` doesn't need to change when a new notification channel is added — only a new implementation class needs to be written. This is the Open/Closed Principle: open for extension, closed for modification.

**Security — How do you prevent one user from seeing another's data?**
Every repository query that fetches applications includes `AND user_id = :userId`. The `userId` comes from the authenticated session, not from the URL. Even if someone guesses another application's ID, the query returns empty because the user_id doesn't match. Returning 404 (not 403) also avoids leaking that the application exists at all.
