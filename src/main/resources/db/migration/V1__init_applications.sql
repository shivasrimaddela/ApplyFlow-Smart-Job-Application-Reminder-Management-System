-- Milestone 1 schema: a single applications table.
-- users, companies, resume_versions, reminders and notification_logs
-- arrive as later Flyway versions (V2, V3, ...).

CREATE TABLE applications (
    id                   BIGSERIAL PRIMARY KEY,
    company_name         VARCHAR(150) NOT NULL,
    job_title           VARCHAR(150) NOT NULL,
    job_url             TEXT,
    location            VARCHAR(150),
    employment_type      VARCHAR(50)  NOT NULL,
    status              VARCHAR(40)  NOT NULL,
    applied_date        DATE,
    deadline            TIMESTAMP,
    resume_version_label VARCHAR(100),
    notes               TEXT,
    version             BIGINT       NOT NULL DEFAULT 0,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Frequent query patterns for this table:
-- "all applications for a user filtered by status" and
-- "applications ordered by deadline".
CREATE INDEX idx_applications_status   ON applications (status);
CREATE INDEX idx_applications_deadline ON applications (deadline);
