package com.applyflow.repository;

import com.applyflow.entity.JobApplication;
import com.applyflow.entity.Reminder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ReminderRepositoryTest {

    @Autowired ReminderRepository reminderRepository;
    @Autowired JobApplicationRepository applicationRepository;
    @Autowired TestEntityManager em;

    private JobApplication app;

    @BeforeEach
    void setUp() {
        reminderRepository.deleteAll();
        applicationRepository.deleteAll();

        app = new JobApplication();
        app.setCompanyName("Acme");
        app.setJobTitle("Dev");
        app.setEmploymentType("FULL_TIME");
        app.setStatus(com.applyflow.entity.ApplicationStatus.APPLIED);
        app.setAppliedDate(LocalDate.now());
        app = applicationRepository.save(app);
    }

    // ── findDueReminders ─────────────────────────────────────────────────────

    @Test
    void findDueReminders_returnsPendingPastDue() {
        reminderRepository.save(reminder("DEADLINE", "PENDING", LocalDateTime.now().minusMinutes(1), null));

        List<Reminder> due = reminderRepository.findDueReminders(LocalDateTime.now());

        assertThat(due).hasSize(1);
    }

    @Test
    void findDueReminders_excludesFutureReminders() {
        reminderRepository.save(reminder("DEADLINE", "PENDING", LocalDateTime.now().plusHours(1), null));

        List<Reminder> due = reminderRepository.findDueReminders(LocalDateTime.now());

        assertThat(due).isEmpty();
    }

    @Test
    void findDueReminders_excludesLockedReminders() {
        reminderRepository.save(reminder("DEADLINE", "PENDING",
                LocalDateTime.now().minusMinutes(1),
                LocalDateTime.now().plusMinutes(5))); // still locked

        List<Reminder> due = reminderRepository.findDueReminders(LocalDateTime.now());

        assertThat(due).isEmpty();
    }

    @Test
    void findDueReminders_includesExpiredLock() {
        reminderRepository.save(reminder("DEADLINE", "PENDING",
                LocalDateTime.now().minusMinutes(10),
                LocalDateTime.now().minusMinutes(1))); // lock expired

        List<Reminder> due = reminderRepository.findDueReminders(LocalDateTime.now());

        assertThat(due).hasSize(1);
    }

    @Test
    void findDueReminders_excludesSentReminders() {
        Reminder r = reminder("DEADLINE", "SENT", LocalDateTime.now().minusMinutes(1), null);
        reminderRepository.save(r);

        List<Reminder> due = reminderRepository.findDueReminders(LocalDateTime.now());

        assertThat(due).isEmpty();
    }

    // ── tryLock ──────────────────────────────────────────────────────────────

    @Test
    void tryLock_acquiresLock_whenNotLocked() {
        Reminder r = reminderRepository.save(
                reminder("DEADLINE", "PENDING", LocalDateTime.now().minusMinutes(1), null));
        em.flush();
        em.clear();

        LocalDateTime now = LocalDateTime.now();
        int updated = reminderRepository.tryLock(r.getId(), now, now.plusMinutes(5));
        em.flush();
        em.clear();

        assertThat(updated).isEqualTo(1);
        Reminder locked = reminderRepository.findById(r.getId()).orElseThrow();
        assertThat(locked.getLockedUntil()).isAfter(now);
        assertThat(locked.getAttempts()).isEqualTo(1);
    }

    @Test
    void tryLock_fails_whenAlreadyLocked() {
        LocalDateTime futurelock = LocalDateTime.now().plusMinutes(5);
        Reminder r = reminderRepository.save(
                reminder("DEADLINE", "PENDING", LocalDateTime.now().minusMinutes(1), futurelock));

        LocalDateTime now = LocalDateTime.now();
        int updated = reminderRepository.tryLock(r.getId(), now, now.plusMinutes(10));

        assertThat(updated).isEqualTo(0);
    }

    // ── cancelPendingRemindersForApplication ─────────────────────────────────

    @Test
    void cancelPendingReminders_cancelsPendingOnly() {
        reminderRepository.save(reminder("DEADLINE", "PENDING", LocalDateTime.now().plusHours(1), null));
        reminderRepository.save(reminder("FOLLOW_UP", "SENT", LocalDateTime.now().minusHours(1), null));

        int cancelled = reminderRepository.cancelPendingRemindersForApplication(app.getId());

        assertThat(cancelled).isEqualTo(1);
        List<Reminder> all = reminderRepository.findAll();
        assertThat(all).anyMatch(r -> "CANCELLED".equals(r.getStatus()));
        assertThat(all).anyMatch(r -> "SENT".equals(r.getStatus()));
    }

    @Test
    void cancelPendingReminders_returnsZero_whenNoPending() {
        reminderRepository.save(reminder("DEADLINE", "SENT", LocalDateTime.now().minusHours(1), null));

        int cancelled = reminderRepository.cancelPendingRemindersForApplication(app.getId());

        assertThat(cancelled).isEqualTo(0);
    }

    // ── existsByApplicationIdAndReminderTypeAndStatus ────────────────────────

    @Test
    void existsByApplicationIdAndReminderTypeAndStatus_returnsTrue_whenExists() {
        reminderRepository.save(reminder("DEADLINE", "PENDING", LocalDateTime.now().plusHours(1), null));

        boolean exists = reminderRepository
                .existsByApplicationIdAndReminderTypeAndStatus(app.getId(), "DEADLINE", "PENDING");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByApplicationIdAndReminderTypeAndStatus_returnsFalse_whenAbsent() {
        boolean exists = reminderRepository
                .existsByApplicationIdAndReminderTypeAndStatus(app.getId(), "DEADLINE", "PENDING");

        assertThat(exists).isFalse();
    }

    // ── helper ───────────────────────────────────────────────────────────────

    private Reminder reminder(String type, String status, LocalDateTime nextAttemptAt, LocalDateTime lockedUntil) {
        Reminder r = new Reminder();
        r.setApplication(app);
        r.setReminderType(type);
        r.setScheduledAt(nextAttemptAt);
        r.setNextAttemptAt(nextAttemptAt);
        r.setStatus(status);
        r.setLockedUntil(lockedUntil);
        return r;
    }
}
