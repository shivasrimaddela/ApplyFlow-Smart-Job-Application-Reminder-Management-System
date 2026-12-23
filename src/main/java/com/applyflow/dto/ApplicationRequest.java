package com.applyflow.dto;

import com.applyflow.entity.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Request body for creating or replacing an application.
 * Validation annotations run before the controller method executes.
 */
public record ApplicationRequest(

        @NotBlank(message = "companyName must not be blank")
        @Size(max = 150)
        String companyName,

        @NotBlank(message = "jobTitle must not be blank")
        @Size(max = 150)
        String jobTitle,

        @Size(max = 500)
        String jobUrl,

        @Size(max = 150)
        String location,

        @NotBlank(message = "employmentType must not be blank")
        @Size(max = 50)
        String employmentType,

        @NotNull(message = "status must not be null")
        ApplicationStatus status,

        LocalDate appliedDate,

        LocalDateTime deadline,

        @Size(max = 100)
        String resumeVersionLabel,

        @Size(max = 5000)
        String notes
) {
}
