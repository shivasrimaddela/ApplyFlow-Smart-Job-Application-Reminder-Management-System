# ApplyFlow — Everything Explained

## 1. The Folder Structure

```
C:\Users\shiva\Apply Flow\
│
├── pom.xml                          ← Maven config (your project's "ingredients list")
├── .gitignore                       ← tells Git which files NOT to track
├── README.md                        ← project documentation
│
├── src\
│   └── main\
│       ├── java\com\applyflow\      ← all your Java source code
│       │   ├── ApplyFlowApplication.java     ← entry point, starts everything
│       │   ├── entity\
│       │   │   ├── JobApplication.java       ← represents one row in the DB table
│       │   │   └── ApplicationStatus.java    ← the allowed status values
│       │   ├── dto\
│       │   │   ├── ApplicationRequest.java   ← shape of incoming API data
│       │   │   └── ApplicationResponse.java  ← shape of outgoing API data
│       │   ├── repository\
│       │   │   └── JobApplicationRepository.java  ← talks to PostgreSQL
│       │   ├── service\
│       │   │   └── JobApplicationService.java     ← business logic lives here
│       │   ├── controller\
│       │   │   └── JobApplicationController.java  ← handles HTTP requests
│       │   └── exception\
│       │       ├── ResourceNotFoundException.java
│       │       └── GlobalExceptionHandler.java    ← converts errors to JSON
│       │
│       └── resources\
│           ├── application.yml               ← app config (port, DB connection)
│           └── db\migration\
│               └── V1__init_applications.sql ← creates the DB table
│
└── target\                          ← compiled .class files (auto-generated, ignore)
```

---

## 2. What Each Tech Term Means

### Maven
Maven is a build tool for Java. Its job is two things: download all the libraries your project needs, and compile + package your code into a runnable file. `pom.xml` is its config file — think of it as a shopping list that says "my project needs Spring Boot, PostgreSQL driver, Flyway, etc." When you ran the compile command, Maven went to the internet, downloaded all those libraries, and stored them in `C:\Users\shiva\.m2` (called the local repository). The next run is instant because they're already cached.

### Spring Boot
Spring Boot is a framework that makes building Java web applications much less painful. Without it, you'd have to manually configure a web server, database connection, JSON serialization, and dozens of other things. Spring Boot does all that automatically — that's what "auto-configuration" means. When you ran `spring-boot:run`, it started an embedded Tomcat web server inside your Java process. You didn't install Tomcat separately; it came bundled inside the Spring Boot jar.

### `@SpringBootApplication`
This one annotation on `ApplyFlowApplication.java` does three things at once:
- Enables auto-configuration (Spring sets up DB connections, web server, etc. automatically)
- Enables component scanning (Spring looks at every class under `com.applyflow` and registers the ones marked with `@Service`, `@RestController`, etc.)
- Marks this as the configuration root

### PostgreSQL
PostgreSQL is a relational database — it stores data in tables with rows and columns, exactly like a spreadsheet, but with proper querying, relationships, and transactions. Your data is stored on disk at `C:\Program Files\PostgreSQL\19\data`. When your Spring Boot app needs to save or fetch an application, it sends a SQL query to PostgreSQL over the network (port 5432 on localhost). PostgreSQL 19 is the version you have installed.

### JDBC Driver (`postgresql` dependency in pom.xml)
JDBC (Java Database Connectivity) is the standard Java interface for talking to databases. The PostgreSQL JDBC driver is the translator — it takes Java method calls and converts them into the network protocol PostgreSQL understands. Without this jar, Java wouldn't know how to send SQL to PostgreSQL.

### JPA and Hibernate
JPA (Jakarta Persistence API) is a standard that says "here's how Java objects should map to database tables." Hibernate is the most popular implementation of that standard. Together they let you write Java classes and annotations instead of raw SQL for most operations. When you annotated `JobApplication.java` with `@Entity`, you told Hibernate: "this class maps to a database table." Hibernate then generates the SQL automatically when you call `repository.save(app)`.

### Flyway
Flyway is a database migration tool. The problem it solves: your Java code and your database schema must stay in sync. If you add a new column to the DB but forget to update the code (or vice versa), the app crashes. Flyway tracks which SQL scripts have been run against the database using a table called `flyway_schema_history`. When the app starts, Flyway checks that table, sees `V1__init_applications.sql` hasn't been applied yet, runs it, and records it. If you restart the app, Flyway sees it's already been applied and skips it. Future changes go into `V2__...sql`, `V3__...sql`, and so on — always forward, never re-run.

### `ddl-auto: validate`
This is a Hibernate setting. It means: "on startup, check that my Java entity classes match the actual database schema — if they don't match, crash immediately with a clear error." We use `validate` because Flyway owns the schema. The alternative `ddl-auto: create` would let Hibernate recreate the table on every restart, wiping all your data. Never use that in production.

### REST API
REST (Representational State Transfer) is a style for building web APIs over HTTP. The core idea: every resource (like a job application) has a URL, and you use HTTP methods to act on it. `POST` creates, `GET` reads, `PUT` replaces, `PATCH` partially updates, `DELETE` removes. Your API follows this pattern at `/api/v1/applications`. The `v1` in the URL is versioning — if you ever break the API contract, you create `/api/v2` and old clients still work.

### `@RestController` and `@RequestMapping`
`@RestController` tells Spring: "this class handles HTTP requests, and every method's return value should be converted to JSON automatically." `@RequestMapping("/api/v1/applications")` sets the base URL for all methods in that class. So when a request arrives at `POST /api/v1/applications`, Spring finds this controller, calls the `create` method, and serializes the result to JSON.

### `@Service`
This annotation marks `JobApplicationService` as a Spring-managed component containing business logic. Spring creates one instance of it and injects it wherever it's needed (the controller gets it via its constructor). This is called Dependency Injection — instead of `new JobApplicationService()`, Spring hands the controller a pre-built instance.

### DTO (Data Transfer Object)
`ApplicationRequest` and `ApplicationResponse` are DTOs. They represent data travelling between the client and your API. The important point: they are separate from the entity (`JobApplication`). The entity is what gets stored in the database; the DTO is what the API receives and returns. This matters because sometimes you want to hide internal fields (like `version`, `createdAt`) or reshape the data before sending it. `ApplicationResponse.from(app)` is the conversion step — it maps the entity to the response shape.

### Java `record`
`record` is a Java 16+ feature. It creates an immutable class with all fields set in the constructor. `public record ApplicationRequest(String companyName, String jobTitle, ...)` automatically generates a constructor, getters (called `companyName()`, not `getCompanyName()`), `equals()`, `hashCode()`, and `toString()`. It's perfect for DTOs since they just carry data and shouldn't change.

### `@Valid` and Bean Validation
When the controller method has `@Valid @RequestBody ApplicationRequest request`, Spring runs the validation annotations (`@NotBlank`, `@Size`, `@NotNull`) on the incoming JSON before the method body executes. If anything fails, Spring throws `MethodArgumentNotValidException`, which the `GlobalExceptionHandler` catches and returns as a readable JSON error with field-by-field details, instead of a confusing 500 error.

### `@Transactional`
A database transaction is a group of operations that either all succeed or all fail together. If your service method does three database writes and the third one fails, `@Transactional` automatically rolls back the first two, leaving the database in a clean state. `@Transactional(readOnly = true)` on `list()` and `getById()` tells the database "this is a read-only operation" — the database can skip locking overhead and perform faster.

### `@Version` (Optimistic Locking)
The `version` column in `JobApplication` is managed by Hibernate for optimistic locking. Here's the problem it solves: two people read application ID 1 at the same time (both see version=0), both make changes, and both try to save. Without locking, the second save silently overwrites the first. With `@Version`, when the second save runs, Hibernate checks "is the version in the DB still 0?" — it's now 1 (from the first save), so Hibernate throws an error instead of silently losing data.

### `@PrePersist` and `@PreUpdate`
These are JPA lifecycle hooks. `@PrePersist` runs just before a new row is inserted — it sets `createdAt` and `updatedAt` to now. `@PreUpdate` runs just before an existing row is updated — it sets `updatedAt` to now. This means timestamps are managed automatically in Java, not in SQL triggers.

### `GlobalExceptionHandler` and `@RestControllerAdvice`
Instead of wrapping every service method in a try-catch, `@RestControllerAdvice` registers a global handler. When any exception propagates out of any controller, Spring routes it here. The handler converts it to a consistent JSON shape: `{ "timestamp": "...", "status": 404, "error": "Application 99 not found" }`. Every client gets the same error format regardless of what went wrong.

### Pageable and `Page<T>`
Pagination means returning results in chunks instead of all at once. If you have 1000 applications, returning all 1000 in one API call wastes memory and bandwidth. `Pageable` carries the page number, page size, and sort instructions. `@PageableDefault(size = 20)` means: if the client doesn't specify, default to 20 per page. The client can request `GET /api/v1/applications?page=1&size=10` to get the second page of 10. The response includes `totalElements`, `totalPages`, and `first`/`last` flags so the frontend knows how many pages exist.

---

## 3. How the Database Was Created

**Step 1 — PostgreSQL installed itself**
When you ran the PostgreSQL 19 installer, it created the Windows service (which starts automatically at boot), the data directory at `C:\Program Files\PostgreSQL\19\data`, and the default superuser account `postgres`.

**Step 2 — `applyflow_db` was created**
I ran this command (which you saw succeed earlier):
```
$env:PGPASSWORD = "root"
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -c "CREATE DATABASE applyflow_db;"
```
Breaking it down:
- `$env:PGPASSWORD = "root"` — sets the password in an environment variable so psql doesn't ask you interactively
- `psql.exe` — the PostgreSQL command-line client
- `-U postgres` — connect as the `postgres` superuser
- `-c "CREATE DATABASE applyflow_db;"` — run this SQL command and exit

This created an empty database named `applyflow_db`.

**Step 3 — Flyway created the table**
When you ran `spring-boot:run`, Flyway connected to `applyflow_db` and ran `V1__init_applications.sql`. That SQL file created the `applications` table with all its columns, and two indexes. Flyway also created its own `flyway_schema_history` table to record that V1 has been applied. You can see this in pgAdmin if you open `applyflow_db` → Schemas → public → Tables.

---

## 4. How a Request Flows Through the Code

When you called `POST /api/v1/applications` with the Microsoft JSON body, this is exactly what happened, step by step:

```
Your curl/Postman
       |
       | HTTP POST with JSON body
       ▼
JobApplicationController.create()
  - Spring sees @Valid, runs validation on ApplicationRequest
  - companyName is not blank ✓, jobTitle is not blank ✓, status is not null ✓
       |
       ▼
JobApplicationService.create()
  - @Transactional opens a database transaction
  - new JobApplication() creates an empty entity object
  - applyFields() copies values from request → entity
       |
       ▼
JobApplicationRepository.save(app)
  - Hibernate's @PrePersist fires: sets createdAt and updatedAt
  - Hibernate generates: INSERT INTO applications (...) VALUES (...)
  - PostgreSQL executes it, returns the generated id=1
  - Transaction commits
       |
       ▼
ApplicationResponse.from(app)
  - Converts the entity to a response DTO
       |
       ▼
Spring serializes the response to JSON
       |
       | HTTP 201 Created + JSON body
       ▼
You receive the saved application with id:1
```

---

## 5. The Commands Explained

### `mvn compile`
Compiles all Java source files in `src/main/java` into `.class` bytecode files in `target/classes`. This is just compilation — it doesn't start anything.

### `mvn spring-boot:run`
Compiles the code (if needed), then starts the embedded Tomcat server inside a JVM process. The app keeps running until you press Ctrl+C. This is what you use during development.

### The `$env:JAVA_HOME` line
`JAVA_HOME` is an environment variable that tells Maven where your JDK is installed. Without it, Maven sometimes can't find the right Java version. Setting it in PowerShell with `$env:` makes it available only for that terminal session.

### `netstat -ano | findstr ":8080"`
`netstat -ano` lists every active network connection and listening port on Windows. `-a` shows all connections, `-n` shows numbers instead of resolving hostnames, `-o` shows the process ID. Piping it to `findstr ":8080"` filters for lines containing `:8080`. This is how we found that process 5392 (Tomcat9) was already using port 8080.

---

## 6. Complete Implementation Plan for the Remaining Milestones

---

### Milestone 2 — Full Schema + Business Rules
**New files:** `V2__add_users_companies_resumes.sql`, `User.java`, `Company.java`, `ResumeVersion.java`, `StatusTransitionValidator.java`

What gets built:
- `users` table (id, name, email, password_hash, created_at)
- `companies` table (id, name, website)
- `resume_versions` table (id, user_id, version_name, file_path, created_at)
- `applications` table gets new columns: `user_id` (foreign key → users), `company_id` (foreign key → companies), `resume_version_id` (foreign key → resume_versions)
- Status transition rules enforced in the service layer — `SAVED → APPLIED → ASSESSMENT → INTERVIEW → OFFER/REJECTED/WITHDRAWN` only. Invalid jumps return a 409 error.
- Search by company name and job title, sort by deadline, filter by status
- Flyway migration `V2` runs automatically on next startup

**New concepts you'll learn:** foreign keys, SQL JOINs, enums as state machines, database constraints.

---

### Milestone 3 — Authentication and Security
**New files:** `SecurityConfig.java`, `UserService.java`, `AuthController.java`, `CustomUserDetailsService.java`

What gets built:
- `POST /api/v1/auth/register` — creates a user, hashes the password with BCrypt
- `POST /api/v1/auth/login` — verifies credentials, creates an HTTP session
- `POST /api/v1/auth/logout` — clears the session
- `GET /api/v1/auth/me` — returns the currently logged-in user
- Every `applications` endpoint now checks ownership: you can only see and edit your own applications. Someone knowing your application's ID can't read it if they're logged in as a different user.
- HTTP-only session cookies (the session token is never visible to JavaScript — prevents XSS attacks from stealing it)
- CSRF protection enabled

**New concepts:** BCrypt hashing (passwords are stored as irreversible hashes, not plain text), Spring Security filter chain, session management, HTTP-only cookies.

---

### Milestone 4 — React Frontend
**New folder:** `C:\Users\shiva\Apply Flow\frontend\`

What gets built using Vite + React + Tailwind CSS:
- Login and registration pages
- Dashboard showing total applications, counts per status, upcoming deadlines
- Applications table with search, filter by status, sort by deadline
- Add/edit application form with all fields
- Resume versions page
- Axios client configured to send credentials with every request (so the session cookie travels with API calls)
- React Router for navigation between pages

**New concepts:** component-based UI, client-side routing, Axios interceptors, controlled form inputs, conditional rendering.

---

### Milestone 5 — Email Reminders (The Core Feature)
**New files:** `Reminder.java`, `NotificationLog.java`, `NotificationService.java` (interface), `EmailNotificationService.java`, `ReminderScheduler.java`, `V3__add_reminders.sql`

What gets built:
- `reminders` table with columns: `application_id`, `user_id`, `reminder_type` (DEADLINE / FOLLOW_UP), `scheduled_at`, `status` (PENDING / SENT / FAILED), `attempts`, `locked_until`
- `notification_logs` table recording every delivery attempt
- `NotificationService` interface with one method: `sendNotification(Reminder reminder)`. `EmailNotificationService` implements it. This design means you can add SMS or in-app notifications later by adding a new implementation without touching the scheduler.
- Spring Scheduler polls the database every 30 seconds for reminders where `status = PENDING` and `scheduled_at <= now`
- Spring Mail sends emails via SMTP
- Mailpit runs locally (a fake inbox) so you can see the emails without a real email account
- Email templates for deadline reminders and follow-up reminders

**New concepts:** interface + implementation pattern (OOP), Spring's `@Scheduled`, SMTP protocol, Mailpit for local email testing.

---

### Milestone 6 — Concurrency and Reliability
**Changes to:** `ReminderScheduler.java`, new `ReminderWorker.java`, `ReminderClaimService.java`

What gets built:
- `ThreadPoolExecutor` with 5 worker threads. Instead of one thread processing reminders one by one, five threads process different reminders simultaneously.
- `SELECT ... FOR UPDATE SKIP LOCKED` — when a worker claims a batch of reminders inside a transaction, it locks those rows. Other workers automatically skip locked rows and claim different ones. No two workers ever send the same email.
- Worker lease: a claimed reminder gets `locked_until = now + 2 minutes`. If the worker crashes before finishing, a recovery job finds reminders where `locked_until < now` and status is still PROCESSING, and re-queues them.
- Exponential backoff retry: failed email → retry after 1 min, then 2 min, then 4 min, then 8 min, then mark as permanently FAILED.
- Idempotency key stored in `notification_logs` to detect if an email was already sent before retrying.

**New concepts:** `ExecutorService`, `ThreadPoolExecutor`, race conditions, database-level locking, `FOR UPDATE SKIP LOCKED`, retry with backoff, idempotency.

---

### Milestone 7 — Tests
**New files:** under `src/test/java/com/applyflow/`

What gets built:
- Unit tests with JUnit 5 + Mockito: test `JobApplicationService` by mocking the repository. Verify that status transition rules work, that `ResourceNotFoundException` is thrown for missing IDs, that the correct SQL calls are made.
- Integration tests with `@SpringBootTest`: start the full application context against a real test database, call the actual REST endpoints, verify the response JSON and the database state.
- Repository tests with `@DataJpaTest`: test only the database layer against an embedded H2 database.
- Scheduler tests: verify that due reminders are picked up and that already-processed ones are skipped.

**New concepts:** mocking dependencies, test slices (`@WebMvcTest`, `@DataJpaTest`), `@SpringBootTest`, assertion libraries.

---

### Milestone 8 — Docker and Deployment
**New files:** `Dockerfile`, `docker-compose.yml`

What gets built:
- `Dockerfile` for the Spring Boot backend: multi-stage build (compile in one container, run in a smaller one)
- `Dockerfile` for the React frontend: build with Node, serve with Nginx
- `docker-compose.yml` that starts three containers together: PostgreSQL, Mailpit, and your Spring Boot app. One command (`docker compose up`) starts everything.
- GitHub Actions workflow: on every push, it compiles the code and runs tests automatically
- README with setup instructions so anyone can clone the repo and run it

**New concepts:** Docker containers, images, multi-stage builds, Docker Compose networking, environment variable injection, CI/CD pipelines.

---

### Milestone 9 — Real Users
What gets done:
- Ask 3–5 classmates to register and use it for their placement season
- Fix the bugs that only appear when real people use it
- Add status history table: every time an application's status changes, record the old status, new status, and timestamp — giving users a full timeline
- Improve the dashboard with Recharts graphs (applications by status, weekly application trend)
- Add application export to CSV

**Why this matters for interviews:** you can say "five users tracked 80+ applications during their placement season" instead of "I built a project." Real usage gives you concrete numbers and actual bug stories to tell.

---

### Summary Table

| Milestone | Main additions | Key CS concept |
|---|---|---|
| ✅ 1 | Applications CRUD, PostgreSQL, Flyway | REST, JPA, SQL |
| 2 | Users, companies, status rules | Foreign keys, state machines |
| 3 | Login, sessions, ownership | Security, hashing, auth |
| 4 | React dashboard | Frontend, HTTP client |
| 5 | Email reminders, scheduler | SMTP, interfaces, scheduling |
| 6 | Concurrent workers, retries | Threads, locking, idempotency |
| 7 | Automated tests | Unit/integration testing |
| 8 | Docker, CI/CD | Containers, deployment |
| 9 | Real users, polish | Product thinking |

Ready to start Milestone 2 whenever you are.