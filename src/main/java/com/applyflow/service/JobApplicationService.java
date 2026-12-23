package com.applyflow.service;

import com.applyflow.dto.ApplicationRequest;
import com.applyflow.dto.ApplicationResponse;
import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.JobApplication;
import com.applyflow.exception.ResourceNotFoundException;
import com.applyflow.repository.JobApplicationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for applications. All write methods run inside a
 * transaction (@Transactional), so a failure leaves no partial changes.
 */
@Service
public class JobApplicationService {

    private static final String RESOURCE = "Application";

    private final JobApplicationRepository repository;

    public JobApplicationService(JobApplicationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ApplicationResponse create(ApplicationRequest request) {
        JobApplication app = new JobApplication();
        applyFields(app, request);
        return ApplicationResponse.from(repository.save(app));
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> list(ApplicationStatus status, Pageable pageable) {
        Page<JobApplication> page = (status == null)
                ? repository.findAll(pageable)
                : repository.findByStatus(status, pageable);
        return page.map(ApplicationResponse::from);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getById(Long id) {
        return ApplicationResponse.from(findOrThrow(id));
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationRequest request) {
        JobApplication app = findOrThrow(id);
        applyFields(app, request);
        return ApplicationResponse.from(app);
    }

    /**
     * Status changes go through a dedicated method so that Milestone 2
     * can add transition rules (SAVED -> APPLIED -> ... ) and reminder
     * cancellation here, without touching the general update path.
     */
    @Transactional
    public ApplicationResponse updateStatus(Long id, ApplicationStatus status) {
        JobApplication app = findOrThrow(id);
        app.setStatus(status);
        return ApplicationResponse.from(app);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE, id);
        }
        repository.deleteById(id);
    }

    private JobApplication findOrThrow(Long id) {
        return repository.findById(id)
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
