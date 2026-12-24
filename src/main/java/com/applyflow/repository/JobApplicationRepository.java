package com.applyflow.repository;

import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    // ownership check
    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);

    // list queries scoped to user
    Page<JobApplication> findByUserId(Long userId, Pageable pageable);
    Page<JobApplication> findByUserIdAndStatus(Long userId, ApplicationStatus status, Pageable pageable);
    Page<JobApplication> findByUserIdAndCompanyNameContainingIgnoreCase(Long userId, String companyName, Pageable pageable);
    Page<JobApplication> findByUserIdAndStatusAndCompanyNameContainingIgnoreCase(Long userId, ApplicationStatus status, String companyName, Pageable pageable);

    // kept for backwards-compat / tests
    Page<JobApplication> findByStatus(ApplicationStatus status, Pageable pageable);
    Page<JobApplication> findByCompanyNameContainingIgnoreCase(String companyName, Pageable pageable);
    Page<JobApplication> findByJobTitleContainingIgnoreCase(String jobTitle, Pageable pageable);
    Page<JobApplication> findByStatusAndCompanyNameContainingIgnoreCase(ApplicationStatus status, String companyName, Pageable pageable);
}
