package com.applyflow.service;

import com.applyflow.entity.ApplicationStatus;
import com.applyflow.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.*;

class StatusTransitionValidatorTest {

    private final StatusTransitionValidator validator = new StatusTransitionValidator();

    // ── valid transitions ────────────────────────────────────────────────────

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "SAVED,     APPLIED",
        "SAVED,     WITHDRAWN",
        "APPLIED,   ASSESSMENT",
        "APPLIED,   INTERVIEW",
        "APPLIED,   OFFER",
        "APPLIED,   REJECTED",
        "APPLIED,   WITHDRAWN",
        "ASSESSMENT,INTERVIEW",
        "ASSESSMENT,OFFER",
        "ASSESSMENT,REJECTED",
        "ASSESSMENT,WITHDRAWN",
        "INTERVIEW, OFFER",
        "INTERVIEW, REJECTED",
        "INTERVIEW, WITHDRAWN",
        "OFFER,     WITHDRAWN"
    })
    void validTransitions(ApplicationStatus from, ApplicationStatus to) {
        assertThatNoException().isThrownBy(() -> validator.validate(from, to));
    }

    // ── same-status is always a no-op ────────────────────────────────────────

    @ParameterizedTest(name = "same status {0}")
    @CsvSource({"SAVED", "APPLIED", "ASSESSMENT", "INTERVIEW", "OFFER", "REJECTED", "WITHDRAWN"})
    void sameStatusIsNoOp(ApplicationStatus status) {
        assertThatNoException().isThrownBy(() -> validator.validate(status, status));
    }

    // ── invalid transitions ──────────────────────────────────────────────────

    @ParameterizedTest(name = "{0} -> {1} must be rejected")
    @CsvSource({
        "SAVED,     INTERVIEW",
        "SAVED,     OFFER",
        "SAVED,     REJECTED",
        "APPLIED,   SAVED",
        "REJECTED,  APPLIED",
        "WITHDRAWN, APPLIED",
        "OFFER,     APPLIED"
    })
    void invalidTransitionsThrow(ApplicationStatus from, ApplicationStatus to) {
        assertThatThrownBy(() -> validator.validate(from, to))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    // ── reminder cancellation ────────────────────────────────────────────────

    @Test
    void terminalStatusesShouldCancelReminders() {
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.OFFER)).isTrue();
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.REJECTED)).isTrue();
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.WITHDRAWN)).isTrue();
    }

    @Test
    void nonTerminalStatusesShouldNotCancelReminders() {
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.SAVED)).isFalse();
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.APPLIED)).isFalse();
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.ASSESSMENT)).isFalse();
        assertThat(validator.shouldCancelPendingReminders(ApplicationStatus.INTERVIEW)).isFalse();
    }
}
