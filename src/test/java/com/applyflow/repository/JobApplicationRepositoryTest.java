package com.applyflow.repository;

import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.JobApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class JobApplicationRepositoryTest {

    @Autowired JobApplicationRepository repository;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(application("Google",    "Software Engineer",       ApplicationStatus.APPLIED,   LocalDateTime.of(2026, 3, 1, 18, 0)));
        repository.save(application("Microsoft", "Backend Engineer",        ApplicationStatus.INTERVIEW, LocalDateTime.of(2026, 2, 1, 18, 0)));
        repository.save(application("Google",    "Data Engineer",           ApplicationStatus.SAVED,     LocalDateTime.of(2026, 4, 1, 18, 0)));
        repository.save(application("Amazon",    "Software Dev Engineer",   ApplicationStatus.APPLIED,   LocalDateTime.of(2026, 1, 1, 18, 0)));
    }

    @Test
    void findByStatus_returnsOnlyMatchingStatus() {
        Page<JobApplication> result = repository.findByStatus(
                ApplicationStatus.APPLIED, PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).allMatch(a -> a.getStatus() == ApplicationStatus.APPLIED);
    }

    @Test
    void findByCompanyName_caseInsensitive() {
        Page<JobApplication> result = repository.findByCompanyNameContainingIgnoreCase(
                "google", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).allMatch(a -> a.getCompanyName().equalsIgnoreCase("Google"));
    }

    @Test
    void findByJobTitle_partialMatch() {
        Page<JobApplication> result = repository.findByJobTitleContainingIgnoreCase(
                "engineer", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(4);
    }

    @Test
    void findByStatusAndCompanyName_combinesFilters() {
        Page<JobApplication> result = repository.findByStatusAndCompanyNameContainingIgnoreCase(
                ApplicationStatus.APPLIED, "google", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getJobTitle()).isEqualTo("Software Engineer");
    }

    @Test
    void findAll_sortedByDeadline_returnsInOrder() {
        Page<JobApplication> result = repository.findAll(
                PageRequest.of(0, 10, Sort.by("deadline").ascending()));

        assertThat(result.getContent()).extracting(JobApplication::getCompanyName)
                .containsExactly("Amazon", "Microsoft", "Google", "Google");
    }

    @Test
    void findByStatus_noMatch_returnsEmptyPage() {
        Page<JobApplication> result = repository.findByStatus(
                ApplicationStatus.OFFER, PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isZero();
    }

    // ── helper ───────────────────────────────────────────────────────────────

    private JobApplication application(String company, String title,
                                       ApplicationStatus status, LocalDateTime deadline) {
        JobApplication app = new JobApplication();
        app.setCompanyName(company);
        app.setJobTitle(title);
        app.setEmploymentType("FULL_TIME");
        app.setStatus(status);
        app.setAppliedDate(LocalDate.of(2026, 1, 1));
        app.setDeadline(deadline);
        return app;
    }
}
