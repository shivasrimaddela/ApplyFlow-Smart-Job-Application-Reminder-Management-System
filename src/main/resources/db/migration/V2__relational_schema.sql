CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       name VARCHAR(100) NOT NULL,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE companies (
                           id BIGSERIAL PRIMARY KEY,
                           name VARCHAR(150) NOT NULL,
                           website VARCHAR(255),
                           created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE resume_versions (
                                 id BIGSERIAL PRIMARY KEY,
                                 user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
                                 version_name VARCHAR(100) NOT NULL,
                                 file_path TEXT,
                                 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE applications
    ADD COLUMN user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
    ADD COLUMN company_id BIGINT REFERENCES companies(id),
    ADD COLUMN resume_version_id BIGINT REFERENCES resume_versions(id),
    ADD CONSTRAINT chk_applications_status
        CHECK (status IN ('SAVED','APPLIED','ASSESSMENT','INTERVIEW','OFFER','REJECTED','WITHDRAWN'));

CREATE TABLE reminders (
                           id BIGSERIAL PRIMARY KEY,
                           application_id BIGINT NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
                           user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
                           reminder_type VARCHAR(30) NOT NULL,
                           scheduled_at TIMESTAMP NOT NULL,
                           status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                           attempts INT NOT NULL DEFAULT 0,
                           next_attempt_at TIMESTAMP,
                           locked_until TIMESTAMP,
                           sent_at TIMESTAMP,
                           created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notification_logs (
                                   id BIGSERIAL PRIMARY KEY,
                                   reminder_id BIGINT NOT NULL REFERENCES reminders(id) ON DELETE CASCADE,
                                   attempt_number INT NOT NULL,
                                   delivery_status VARCHAR(20) NOT NULL,
                                   error_message TEXT,
                                   attempted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_applications_user ON applications(user_id);
CREATE INDEX idx_applications_status_user ON applications(user_id, status);
CREATE INDEX idx_reminders_due ON reminders(status, next_attempt_at);
CREATE INDEX idx_reminders_lease        ON reminders(status, locked_until);
CREATE INDEX idx_notification_logs_reminder ON notification_logs(reminder_id);