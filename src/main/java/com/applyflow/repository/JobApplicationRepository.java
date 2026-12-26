package com.applyflow.repository;

import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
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

    // stats
    long countByUserId(Long userId);

    @Query("SELECT a.status, COUNT(a) FROM JobApplication a WHERE a.user.id = :userId GROUP BY a.status")
    List<Object[]> countByUserIdGroupByStatus(@Param("userId") Long userId);

    /**
     * Returns [year-month string, count] for the last 6 months.
     * Uses FUNCTION('TO_CHAR', ...) so it works with PostgreSQL via Hibernate.
     */
    @Query(value = """
            SELECT TO_CHAR(applied_date, 'YYYY-MM') AS month, COUNT(*) AS cnt
            FROM applications
            WHERE user_id = :userId
              AND applied_date >= CURRENT_DATE - INTERVAL '6 months'
            GROUP BY month
            ORDER BY month ASC
            """, nativeQuery = true)
    List<Object[]> countByUserIdGroupByMonth(@Param("userId") Long userId);
}
