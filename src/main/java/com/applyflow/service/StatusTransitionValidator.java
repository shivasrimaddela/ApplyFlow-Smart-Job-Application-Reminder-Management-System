package com.applyflow.service;

import com.applyflow.entity.ApplicationStatus;
import com.applyflow.exception.InvalidStatusTransitionException;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class StatusTransitionValidator {

    private static final Set<ApplicationStatus> TERMINAL_REMINDER_CANCEL_STATUSES =
            EnumSet.of(ApplicationStatus.OFFER, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN);

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS = Map.of(
            ApplicationStatus.SAVED, EnumSet.of(
                    ApplicationStatus.APPLIED,
                    ApplicationStatus.WITHDRAWN
            ),
            ApplicationStatus.APPLIED, EnumSet.of(
                    ApplicationStatus.ASSESSMENT,
                    ApplicationStatus.INTERVIEW,
                    ApplicationStatus.OFFER,
                    ApplicationStatus.REJECTED,
                    ApplicationStatus.WITHDRAWN
            ),
            ApplicationStatus.ASSESSMENT, EnumSet.of(
                    ApplicationStatus.INTERVIEW,
                    ApplicationStatus.OFFER,
                    ApplicationStatus.REJECTED,
                    ApplicationStatus.WITHDRAWN
            ),
            ApplicationStatus.INTERVIEW, EnumSet.of(
                    ApplicationStatus.OFFER,
                    ApplicationStatus.REJECTED,
                    ApplicationStatus.WITHDRAWN
            ),
            ApplicationStatus.OFFER, EnumSet.of(
                    ApplicationStatus.WITHDRAWN
            ),
            ApplicationStatus.REJECTED, EnumSet.noneOf(ApplicationStatus.class),
            ApplicationStatus.WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class)
    );

    public void validate(ApplicationStatus current, ApplicationStatus next) {
        if (current == next) {
            return;
        }
        Set<ApplicationStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, Set.of());
        if (!allowed.contains(next)) {
            throw new InvalidStatusTransitionException(
                    "Cannot transition application status from " + current + " to " + next
            );
        }
    }

    public boolean shouldCancelPendingReminders(ApplicationStatus next) {
        return TERMINAL_REMINDER_CANCEL_STATUSES.contains(next);
    }
}