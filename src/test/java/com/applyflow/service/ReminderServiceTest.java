package com.applyflow.service;

import com.applyflow.entity.JobApplication;
import com.applyflow.entity.Reminder;
import com.applyflow.entity.User;
import com.applyflow.repository.NotificationLogRepository;
import com.applyflow.repository.ReminderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

    @Mock ReminderRepository reminderRepository;
    @Mock NotificationLogRepository notificationLogRepository;
    @Mock EmailService emailService;

    @InjectMocks ReminderService reminderService;

    private User user;
    private JobApplication app;

    @BeforeEach
    void setUp() throws Exception {
        user = new User();
        user.setEmail("user@example.com");
        setId(user, User.class, 1L);

        app = new JobApplication();
        app.setCompanyName("Google");
        app.setJobTitle("SWE");
        app.setEmploymentType("FULL_TIME");
        app.setUser(user);
        app.setDeadline(LocalDateTime.now().plusDays(2));
        setId(app, JobApplication.class, 10L);
    }

    // ── scheduleReminder ─────────────────────────────────────────────────────

    @Test
    void scheduleReminder_createsReminder_whenDeadlineIsFuture() {
        when(reminderRepository.existsByApplicationIdAndReminderTypeAndStatus(10L, "DEADLINE", "PENDING"))
                .thenReturn(false);

        reminderService.scheduleReminder(app);

        verify(reminderRepository).save(any(Reminder.class));
    }

    @Test
    void scheduleReminder_skips_whenReminderAlreadyExists() {
        when(reminderRepository.existsByApplicationIdAndReminderTypeAndStatus(10L, "DEADLINE", "PENDING"))
                .thenReturn(true);

        reminderService.scheduleReminder(app);

        verify(reminderRepository, never()).save(any());
    }

    @Test
    void scheduleReminder_skips_whenDeadlineIsNull() {
        app.setDeadline(null);

        reminderService.scheduleReminder(app);

        verifyNoInteractions(reminderRepository);
    }

    @Test
    void scheduleReminder_skips_whenFireAtIsInPast() {
        // deadline 23 h from now → fireAt = deadline - 24h = 1 h ago
        app.setDeadline(LocalDateTime.now().plusHours(23));

        reminderService.scheduleReminder(app);

        verifyNoInteractions(reminderRepository);
    }

    @Test
    void scheduleReminder_skips_whenUserIsNull() {
        app.setUser(null);

        reminderService.scheduleReminder(app);

        verifyNoInteractions(reminderRepository);
    }

    // ── processOne — success ─────────────────────────────────────────────────

    @Test
    void processOne_success_marksReminderSentAndLogsSuccess() {
        Reminder reminder = pendingReminder(1L, 1);
        when(reminderRepository.tryLock(eq(1L), any(), any())).thenReturn(1);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));

        reminderService.processOne(reminder, LocalDateTime.now());

        assertThat(reminder.getStatus()).isEqualTo("SENT");
        assertThat(reminder.getSentAt()).isNotNull();
        verify(emailService).send(eq("user@example.com"), any(), any());
        verify(notificationLogRepository).save(argThat(log -> "SENT".equals(log.getDeliveryStatus())));
    }

    @Test
    void processOne_lockNotAcquired_doesNothing() {
        Reminder reminder = pendingReminder(2L, 0);
        when(reminderRepository.tryLock(eq(2L), any(), any())).thenReturn(0);

        reminderService.processOne(reminder, LocalDateTime.now());

        verifyNoInteractions(emailService);
        verifyNoInteractions(notificationLogRepository);
    }

    // ── processOne — failure + retry ─────────────────────────────────────────

    @Test
    void processOne_emailFails_logsFailureAndSchedulesRetry() {
        Reminder reminder = pendingReminder(3L, 1);
        when(reminderRepository.tryLock(eq(3L), any(), any())).thenReturn(1);
        when(reminderRepository.findById(3L)).thenReturn(Optional.of(reminder));
        doThrow(new RuntimeException("SMTP error")).when(emailService).send(any(), any(), any());

        reminderService.processOne(reminder, LocalDateTime.now());

        assertThat(reminder.getStatus()).isEqualTo("PENDING");
        assertThat(reminder.getNextAttemptAt()).isAfter(LocalDateTime.now());
        verify(notificationLogRepository).save(argThat(log -> "FAILED".equals(log.getDeliveryStatus())));
    }

    @Test
    void processOne_maxAttemptsExhausted_marksReminderFailed() {
        Reminder reminder = pendingReminder(4L, 3); // attempts == MAX_ATTEMPTS
        when(reminderRepository.tryLock(eq(4L), any(), any())).thenReturn(1);
        when(reminderRepository.findById(4L)).thenReturn(Optional.of(reminder));
        doThrow(new RuntimeException("SMTP error")).when(emailService).send(any(), any(), any());

        reminderService.processOne(reminder, LocalDateTime.now());

        assertThat(reminder.getStatus()).isEqualTo("FAILED");
        assertThat(reminder.getLockedUntil()).isNull();
    }

    @Test
    void processOne_noUserEmail_cancelsReminder() {
        Reminder reminder = pendingReminder(5L, 1);
        reminder.setUser(null);
        when(reminderRepository.tryLock(eq(5L), any(), any())).thenReturn(1);
        when(reminderRepository.findById(5L)).thenReturn(Optional.of(reminder));

        reminderService.processOne(reminder, LocalDateTime.now());

        assertThat(reminder.getStatus()).isEqualTo("CANCELLED");
        verifyNoInteractions(emailService);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Reminder pendingReminder(Long id, int attempts) {
        Reminder r = new Reminder();
        try {
            var f = Reminder.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(r, id);
        } catch (Exception e) { throw new RuntimeException(e); }
        r.setApplication(app);
        r.setUser(user);
        r.setReminderType("DEADLINE");
        r.setScheduledAt(LocalDateTime.now().minusMinutes(5));
        r.setNextAttemptAt(LocalDateTime.now().minusMinutes(5));
        r.setStatus("PENDING");
        r.setAttempts(attempts);
        return r;
    }

    private static void setId(Object obj, Class<?> clazz, Long id) throws Exception {
        var f = clazz.getDeclaredField("id");
        f.setAccessible(true);
        f.set(obj, id);
    }
}
