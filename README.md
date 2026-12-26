# ApplyFlow

Job application tracker with automated deadline and follow-up email reminders.

Stack: Java 21, Spring Boot 3.5, PostgreSQL 17, Flyway. React frontend and
Spring Security arrive in later milestones.

## Run locally (Milestone 1)

1. Install PostgreSQL 17 and create the database:

   ```
   psql -U postgres -c "CREATE DATABASE applyflow_db;"
   ```

2. Point the app at your database (defaults shown):

   ```
   DB_URL=jdbc:postgresql://localhost:5432/applyflow_db
   DB_USER=postgres
   DB_PASSWORD=postgres
   ```

3. Build and run:

   ```
   mvn spring-boot:run
   ```

Flyway applies `db/migration/V1__init_applications.sql` on first start;
Hibernate only validates the mapping against it.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/v1/applications` | Create an application |
| GET | `/api/v1/applications?status=&page=&size=` | Page through applications |
| GET | `/api/v1/applications/{id}` | Get one application |
| PUT | `/api/v1/applications/{id}` | Replace an application |
| PATCH | `/api/v1/applications/{id}/status?status=INTERVIEW` | Change status |
| DELETE | `/api/v1/applications/{id}` | Delete an application |
| GET | `/api/v1/applications/export.csv` | Download all applications as CSV |
| GET | `/api/v1/stats` | Status counts + monthly chart data |
| POST | `/api/v1/auth/register` | Register a new user |
| POST | `/api/v1/auth/login` | Login (session cookie) |
| POST | `/api/v1/auth/logout` | Logout |
| GET | `/api/v1/auth/me` | Current user info |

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
