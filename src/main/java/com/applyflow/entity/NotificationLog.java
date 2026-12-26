package com.applyflow.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification_logs")
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reminder_id", nullable = false)
    private Reminder reminder;

    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber;

    @Column(name = "delivery_status", nullable = false, length = 20)
    private String deliveryStatus;   // SENT | FAILED

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "attempted_at", nullable = false)
    private LocalDateTime attemptedAt;

    @PrePersist
    void onCreate() { this.attemptedAt = LocalDateTime.now(); }

    public static NotificationLog success(Reminder reminder) {
        NotificationLog log = new NotificationLog();
        log.reminder = reminder;
        log.attemptNumber = reminder.getAttempts();
        log.deliveryStatus = "SENT";
        return log;
    }

    public static NotificationLog failure(Reminder reminder, String error) {
        NotificationLog log = new NotificationLog();
        log.reminder = reminder;
        log.attemptNumber = reminder.getAttempts();
        log.deliveryStatus = "FAILED";
        log.errorMessage = error;
        return log;
    }

    public Long getId() { return id; }
    public Reminder getReminder() { return reminder; }
    public int getAttemptNumber() { return attemptNumber; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public String getErrorMessage() { return errorMessage; }
    public LocalDateTime getAttemptedAt() { return attemptedAt; }
}
