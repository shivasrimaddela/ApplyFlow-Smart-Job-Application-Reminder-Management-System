package com.applyflow.dto;

import com.applyflow.entity.JobApplication;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response shape for an application. The API never leaks the entity
 * directly, so database details stay decoupled from the contract.
 */
public record ApplicationResponse(
        Long id,
        String companyName,
        String jobTitle,
        String jobUrl,
        String location,
        String employmentType,
        String status,
        LocalDate appliedDate,
        LocalDateTime deadline,
        String resumeVersionLabel,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ApplicationResponse from(JobApplication app) {
        return new ApplicationResponse(
                app.getId(),
                app.getCompanyName(),
                app.getJobTitle(),
                app.getJobUrl(),
                app.getLocation(),
                app.getEmploymentType(),
                app.getStatus().name(),
                app.getAppliedDate(),
                app.getDeadline(),
                app.getResumeVersionLabel(),
                app.getNotes(),
                app.getCreatedAt(),
                app.getUpdatedAt()
        );
    }
}
