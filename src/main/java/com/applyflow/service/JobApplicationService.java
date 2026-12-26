package com.applyflow.service;

import com.applyflow.dto.ApplicationRequest;
import com.applyflow.dto.ApplicationResponse;
import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.JobApplication;
import com.applyflow.entity.User;
import com.applyflow.exception.ResourceNotFoundException;
import com.applyflow.repository.JobApplicationRepository;
import com.applyflow.repository.ReminderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobApplicationService {

    private static final String RESOURCE = "Application";

    private final JobApplicationRepository repository;
    private final ReminderRepository reminderRepository;
    private final StatusTransitionValidator statusTransitionValidator;
    private final UserService userService;
    private final ReminderService reminderService;

    public JobApplicationService(JobApplicationRepository repository,
                                  ReminderRepository reminderRepository,
                                  StatusTransitionValidator statusTransitionValidator,
                                  UserService userService,
                                  ReminderService reminderService) {
        this.repository = repository;
        this.reminderRepository = reminderRepository;
        this.statusTransitionValidator = statusTransitionValidator;
        this.userService = userService;
        this.reminderService = reminderService;
    }

    @Transactional
    public ApplicationResponse create(ApplicationRequest request, String email) {
        User user = userService.getUserEntityByEmail(email);
        JobApplication app = new JobApplication();
        applyFields(app, request);
        app.setUser(user);
        JobApplication saved = repository.save(app);
        reminderService.scheduleReminder(saved);
        return ApplicationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> list(ApplicationStatus status, String search,
                                          Pageable pageable, String email) {
        User user = userService.getUserEntityByEmail(email);
        Long userId = user.getId();
        Page<JobApplication> page;
        if (status != null && search != null) {
            page = repository.findByUserIdAndStatusAndCompanyNameContainingIgnoreCase(userId, status, search, pageable);
        } else if (status != null) {
            page = repository.findByUserIdAndStatus(userId, status, pageable);
        } else if (search != null) {
            page = repository.findByUserIdAndCompanyNameContainingIgnoreCase(userId, search, pageable);
        } else {
            page = repository.findByUserId(userId, pageable);
        }
        return page.map(ApplicationResponse::from);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getById(Long id, String email) {
        return ApplicationResponse.from(findOrThrow(id, email));
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationRequest request, String email) {
        JobApplication app = findOrThrow(id, email);
        applyFields(app, request);
        JobApplication saved = repository.save(app);
        reminderService.scheduleReminder(saved);
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public ApplicationResponse updateStatus(Long id, ApplicationStatus nextStatus, String email) {
        JobApplication application = findOrThrow(id, email);
        statusTransitionValidator.validate(application.getStatus(), nextStatus);
        application.setStatus(nextStatus);
        JobApplication saved = repository.save(application);
        if (statusTransitionValidator.shouldCancelPendingReminders(nextStatus)) {
            reminderRepository.cancelPendingRemindersForApplication(saved.getId());
        }
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public void delete(Long id, String email) {
        findOrThrow(id, email); // ensures ownership
        repository.deleteById(id);
    }

    private JobApplication findOrThrow(Long id, String email) {
        User user = userService.getUserEntityByEmail(email);
        return repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    private void applyFields(JobApplication app, ApplicationRequest request) {
        app.setCompanyName(request.companyName());
        app.setJobTitle(request.jobTitle());
        app.setJobUrl(request.jobUrl());
        app.setLocation(request.location());
        app.setEmploymentType(request.employmentType());
        app.setStatus(request.status());
        app.setAppliedDate(request.appliedDate());
        app.setDeadline(request.deadline());
        app.setResumeVersionLabel(request.resumeVersionLabel());
        app.setNotes(request.notes());
    }
}
