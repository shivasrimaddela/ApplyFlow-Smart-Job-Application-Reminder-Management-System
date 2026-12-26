package com.applyflow.service;

import com.applyflow.dto.ApplicationRequest;
import com.applyflow.dto.ApplicationResponse;
import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.JobApplication;
import com.applyflow.entity.User;
import com.applyflow.exception.InvalidStatusTransitionException;
import com.applyflow.exception.ResourceNotFoundException;
import com.applyflow.repository.JobApplicationRepository;
import com.applyflow.repository.ReminderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock JobApplicationRepository repository;
    @Mock ReminderRepository reminderRepository;
    @Mock StatusTransitionValidator statusTransitionValidator;
    @Mock UserService userService;
    @Mock ReminderService reminderService;

    @InjectMocks JobApplicationService service;

    private static final String EMAIL = "test@example.com";
    private ApplicationRequest validRequest;
    private User mockUser;

    @BeforeEach
    void setUp() {
        validRequest = new ApplicationRequest(
                "Google", "SWE", "https://example.com", "Bangalore",
                "FULL_TIME", ApplicationStatus.APPLIED,
                LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 2, 1, 18, 0),
                "Backend v1", "notes"
        );
        mockUser = new User();
        try {
            var f = User.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(mockUser, 1L);
        } catch (Exception e) { throw new RuntimeException(e); }
        mockUser.setEmail(EMAIL);
    }

    // ── create ───────────────────────────────────────────────────────────────

    @Test
    void create_savesAndReturnsResponse() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        JobApplication saved = applicationWithId(1L, ApplicationStatus.APPLIED);
        when(repository.save(any())).thenReturn(saved);

        ApplicationResponse response = service.create(validRequest, EMAIL);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.companyName()).isEqualTo("Google");
        assertThat(response.status()).isEqualTo("APPLIED");
        verify(repository).save(any(JobApplication.class));
    }

    // ── getById ──────────────────────────────────────────────────────────────

    @Test
    void getById_returnsResponse_whenFound() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        when(repository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(applicationWithId(1L, ApplicationStatus.SAVED)));

        ApplicationResponse response = service.getById(1L, EMAIL);

        assertThat(response.id()).isEqualTo(1L);
    }

    @Test
    void getById_throws_whenNotFound() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        when(repository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L, EMAIL))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── update ───────────────────────────────────────────────────────────────

    @Test
    void update_appliesFieldsAndReturnsResponse() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        JobApplication existing = applicationWithId(1L, ApplicationStatus.APPLIED);
        when(repository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        ApplicationResponse response = service.update(1L, validRequest, EMAIL);

        assertThat(response.jobTitle()).isEqualTo("SWE");
    }

    // ── updateStatus ─────────────────────────────────────────────────────────

    @Test
    void updateStatus_validTransition_updatesStatus() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        JobApplication app = applicationWithId(1L, ApplicationStatus.APPLIED);
        when(repository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(app));
        when(repository.save(app)).thenReturn(app);
        doNothing().when(statusTransitionValidator).validate(any(), any());
        when(statusTransitionValidator.shouldCancelPendingReminders(ApplicationStatus.INTERVIEW)).thenReturn(false);

        ApplicationResponse response = service.updateStatus(1L, ApplicationStatus.INTERVIEW, EMAIL);

        assertThat(response.status()).isEqualTo("INTERVIEW");
        verify(statusTransitionValidator).validate(ApplicationStatus.APPLIED, ApplicationStatus.INTERVIEW);
        verifyNoInteractions(reminderRepository);
    }

    @Test
    void updateStatus_terminalStatus_cancelsPendingReminders() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        JobApplication app = applicationWithId(1L, ApplicationStatus.INTERVIEW);
        when(repository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(app));
        when(repository.save(app)).thenReturn(app);
        doNothing().when(statusTransitionValidator).validate(any(), any());
        when(statusTransitionValidator.shouldCancelPendingReminders(ApplicationStatus.REJECTED)).thenReturn(true);

        service.updateStatus(1L, ApplicationStatus.REJECTED, EMAIL);

        verify(reminderRepository).cancelPendingRemindersForApplication(1L);
    }

    @Test
    void updateStatus_invalidTransition_throws() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        JobApplication app = applicationWithId(1L, ApplicationStatus.REJECTED);
        when(repository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(app));
        doThrow(new InvalidStatusTransitionException("Cannot transition"))
                .when(statusTransitionValidator).validate(ApplicationStatus.REJECTED, ApplicationStatus.APPLIED);

        assertThatThrownBy(() -> service.updateStatus(1L, ApplicationStatus.APPLIED, EMAIL))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    // ── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_existingId_deletesSuccessfully() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        when(repository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(applicationWithId(1L, ApplicationStatus.APPLIED)));

        assertThatNoException().isThrownBy(() -> service.delete(1L, EMAIL));
        verify(repository).deleteById(1L);
    }

    @Test
    void delete_missingId_throws() {
        when(userService.getUserEntityByEmail(EMAIL)).thenReturn(mockUser);
        when(repository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L, EMAIL))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private JobApplication applicationWithId(Long id, ApplicationStatus status) {
        JobApplication app = new JobApplication();
        try {
            var field = JobApplication.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(app, id);
        } catch (Exception e) { throw new RuntimeException(e); }
        app.setCompanyName("Google");
        app.setJobTitle("SWE");
        app.setJobUrl("https://example.com");
        app.setLocation("Bangalore");
        app.setEmploymentType("FULL_TIME");
        app.setStatus(status);
        app.setAppliedDate(LocalDate.of(2026, 1, 1));
        app.setDeadline(LocalDateTime.of(2026, 2, 1, 18, 0));
        app.setResumeVersionLabel("Backend v1");
        app.setNotes("notes");
        app.setUser(mockUser);
        return app;
    }
}
