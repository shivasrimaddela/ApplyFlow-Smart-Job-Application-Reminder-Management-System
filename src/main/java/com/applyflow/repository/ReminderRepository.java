package com.applyflow.repository;

import com.applyflow.entity.Reminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    /** Cancel all PENDING reminders for an application (called on terminal status). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reminder r
            SET r.status = 'CANCELLED', r.lockedUntil = NULL
            WHERE r.application.id = :applicationId AND r.status = 'PENDING'
            """)
    int cancelPendingRemindersForApplication(@Param("applicationId") Long applicationId);

    /**
     * Find reminders that are due and not currently locked by another scheduler thread.
     * Returns at most 50 per tick to avoid overwhelming the mail server.
     */
    @Query("""
            SELECT r FROM Reminder r
            WHERE r.status = 'PENDING'
              AND r.nextAttemptAt <= :now
              AND (r.lockedUntil IS NULL OR r.lockedUntil < :now)
            ORDER BY r.nextAttemptAt ASC
            LIMIT 50
            """)
    List<Reminder> findDueReminders(@Param("now") LocalDateTime now);

    /** Atomically lock a reminder so no other thread picks it up. */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Reminder r
            SET r.lockedUntil = :lockUntil, r.attempts = r.attempts + 1
            WHERE r.id = :id AND (r.lockedUntil IS NULL OR r.lockedUntil < :now)
            """)
    int tryLock(@Param("id") Long id,
                @Param("now") LocalDateTime now,
                @Param("lockUntil") LocalDateTime lockUntil);

    /** Check if a PENDING reminder already exists for this application and type. */
    boolean existsByApplicationIdAndReminderTypeAndStatus(Long applicationId, String reminderType, String status);
}
