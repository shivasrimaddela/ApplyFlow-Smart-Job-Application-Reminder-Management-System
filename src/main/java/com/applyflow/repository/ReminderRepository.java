package com.applyflow.repository;

import com.applyflow.entity.Reminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reminder r
            SET r.status = 'CANCELLED',
                r.lockedUntil = NULL
            WHERE r.application.id = :applicationId
              AND r.status = 'PENDING'
            """)
    int cancelPendingRemindersForApplication(@Param("applicationId") Long applicationId);
}
