# ApplyFlow

Job application tracker with automated deadline and follow-up email reminders.

Stack: Java 21, Spring Boot 3.5, PostgreSQL 17, Flyway, React 19, Vite, Tailwind CSS v4.

## Milestones

| # | What was built | Status |
|---|---|---|
| 1 | Applications CRUD, PostgreSQL, Flyway | ✅ Done |
| 2 | Relational schema, status transition rules | ✅ Done |
| 3 | Spring Security, session auth, ownership | ✅ Done |
| 4 | React frontend (Dashboard, Applications, Form) | ✅ Done |
| 5 | Email reminders, scheduler, stats API, CSV export | ✅ Done |
| 6 | Concurrent workers, row-level locking, exponential backoff | ✅ Done |
| 7 | Unit tests + DataJpaTest (67 tests, 0 failures) | ✅ Done |
| 8 | Docker, docker-compose, GitHub Actions CI | 🔲 Next |
| 9 | Status history, follow-up reminders, real users | 🔲 |

## Run locally

### Prerequisites
- PostgreSQL 17+ running on `localhost:5432`
- JDK 21
- Node 18+

### 1. Create the database

```
psql -U postgres -c "CREATE DATABASE applyflow_db;"
```

### 2. Start the backend

```
set DB_PASSWORD=<your_postgres_password>
C:\Users\shiva\maven\apache-maven-3.9.6\bin\mvn.cmd spring-boot:run
```

Backend runs on `http://localhost:8081`.

Environment variables (all have defaults):

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/applyflow_db` | JDBC URL |
| `DB_USER` | `postgres` | DB username |
| `DB_PASSWORD` | `root` | DB password |
| `MAIL_HOST` | `smtp.gmail.com` | SMTP host |
| `MAIL_PORT` | `587` | SMTP port |
| `MAIL_USER` | _(empty)_ | SMTP username |
| `MAIL_PASS` | _(empty)_ | SMTP password |
| `MAIL_FROM` | `noreply@applyflow.com` | From address |
| `MAIL_ENABLED` | `false` | Set `true` to send real emails |

### 3. Start the frontend

```
cd frontend
npm install
npm run dev
```

Frontend runs on `http://localhost:5173`. Vite proxies `/api` to `localhost:8081`.

### 4. Run tests

```
call C:\Users\shiva\Apply Flow\run_tests.bat
```

Or directly:

```
set JAVA_HOME=C:\Progra~1\Java\jdk-21
C:\Users\shiva\maven\apache-maven-3.9.6\bin\mvn.cmd test
```

## API

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | No | Register |
| POST | `/api/v1/auth/login` | No | Login (session cookie) |
| POST | `/api/v1/auth/logout` | Yes | Logout |
| GET | `/api/v1/auth/me` | Yes | Current user |
| POST | `/api/v1/applications` | Yes | Create application |
| GET | `/api/v1/applications` | Yes | List (`?status=&search=&page=&size=`) |
| GET | `/api/v1/applications/{id}` | Yes | Get one |
| PUT | `/api/v1/applications/{id}` | Yes | Full update |
| PATCH | `/api/v1/applications/{id}/status?status=INTERVIEW` | Yes | Change status |
| DELETE | `/api/v1/applications/{id}` | Yes | Delete |
| GET | `/api/v1/applications/export.csv` | Yes | Download CSV |
| GET | `/api/v1/stats` | Yes | Status counts + monthly chart data |

Example create body:

```json
{
  "companyName": "Microsoft",
  "jobTitle": "Software Engineer",
  "jobUrl": "https://example.com/job",
  "location": "Hyderabad",
  "employmentType": "FULL_TIME",
  "status": "APPLIED",
  "appliedDate": "2026-12-23",
  "deadline": "2027-01-15T18:00:00",
  "resumeVersionLabel": "Backend v1",
  "notes": "Referred by senior from internship"
}
```

## Database migrations

Flyway applies migrations automatically on startup:

| File | What it creates |
|---|---|
| `V1__init_applications.sql` | `applications` table, 2 indexes |
| `V2__relational_schema.sql` | `users`, `companies`, `resume_versions`, `reminders`, `notification_logs`, FK columns on `applications`, CHECK constraint, 5 indexes |
