package com.applyflow.service;

import com.applyflow.entity.JobApplication;
import com.applyflow.entity.NotificationLog;
import com.applyflow.entity.Reminder;
import com.applyflow.repository.NotificationLogRepository;
import com.applyflow.repository.ReminderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);
    private static final int MAX_ATTEMPTS = 3;
    // Lock held for 5 minutes — prevents another thread from re-picking the same reminder
    private static final int LOCK_MINUTES = 5;

    private final ReminderRepository reminderRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final EmailService emailService;

    public ReminderService(ReminderRepository reminderRepository,
                           NotificationLogRepository notificationLogRepository,
                           EmailService emailService) {
        this.reminderRepository = reminderRepository;
        this.notificationLogRepository = notificationLogRepository;
        this.emailService = emailService;
    }

    /**
     * Called by JobApplicationService on create/update.
     * Creates a DEADLINE reminder 24 h before the deadline if one doesn't already exist.
     */
    @Transactional
    public void scheduleReminder(JobApplication app) {
        if (app.getDeadline() == null || app.getUser() == null) return;

        LocalDateTime fireAt = app.getDeadline().minusHours(24);
        if (fireAt.isBefore(LocalDateTime.now())) return; // deadline already passed

        boolean exists = reminderRepository
                .existsByApplicationIdAndReminderTypeAndStatus(app.getId(), "DEADLINE", "PENDING");
        if (exists) return; // already scheduled

        Reminder reminder = new Reminder();
        reminder.setApplication(app);
        reminder.setUser(app.getUser());
        reminder.setReminderType("DEADLINE");
        reminder.setScheduledAt(fireAt);
        reminder.setNextAttemptAt(fireAt);
        reminder.setStatus("PENDING");
        reminderRepository.save(reminder);
        log.info("Scheduled DEADLINE reminder for application={} at {}", app.getId(), fireAt);
    }

    /**
     * Runs every 60 seconds.
     * Finds due reminders, locks each one, sends the email, logs the result.
     * On failure: retries up to MAX_ATTEMPTS with exponential backoff (5, 10, 20 min).
     */
    @Scheduled(fixedDelay = 60_000)
    public void processDueReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Reminder> due = reminderRepository.findDueReminders(now);
        if (due.isEmpty()) return;

        log.info("Processing {} due reminder(s)", due.size());
        for (Reminder reminder : due) {
            processOne(reminder, now);
        }
    }

    @Transactional
    public void processOne(Reminder reminder, LocalDateTime now) {
        // Try to acquire the lock — returns 0 if another thread already locked it
        int locked = reminderRepository.tryLock(
                reminder.getId(), now, now.plusMinutes(LOCK_MINUTES));
        if (locked == 0) return;

        // Re-fetch with updated attempts count
        Reminder r = reminderRepository.findById(reminder.getId()).orElse(null);
        if (r == null) return;

        String userEmail = r.getUser() != null ? r.getUser().getEmail() : null;
        if (userEmail == null) {
            r.setStatus("CANCELLED");
            reminderRepository.save(r);
            return;
        }

        JobApplication app = r.getApplication();
        String subject = "Reminder: deadline for " + app.getCompanyName() + " – " + app.getJobTitle();
        String body = String.format(
                "Hi,\n\nYour application to %s for the role of %s has a deadline of %s.\n\nGood luck!\n— ApplyFlow",
                app.getCompanyName(), app.getJobTitle(), app.getDeadline());

        try {
            emailService.send(userEmail, subject, body);
            r.setStatus("SENT");
            r.setSentAt(LocalDateTime.now());
            r.setLockedUntil(null);
            reminderRepository.save(r);
            notificationLogRepository.save(NotificationLog.success(r));
        } catch (Exception ex) {
            log.warn("Failed to send reminder id={} attempt={}: {}", r.getId(), r.getAttempts(), ex.getMessage());
            notificationLogRepository.save(NotificationLog.failure(r, ex.getMessage()));

            if (r.getAttempts() >= MAX_ATTEMPTS) {
                r.setStatus("FAILED");
                r.setLockedUntil(null);
            } else {
                // Exponential backoff: 5 min, 10 min, 20 min
                long backoffMinutes = (long) Math.pow(2, r.getAttempts() - 1) * 5;
                r.setNextAttemptAt(LocalDateTime.now().plusMinutes(backoffMinutes));
                r.setLockedUntil(null);
            }
            reminderRepository.save(r);
        }
    }
}
