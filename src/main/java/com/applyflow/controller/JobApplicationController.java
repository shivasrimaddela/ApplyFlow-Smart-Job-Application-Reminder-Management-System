package com.applyflow.controller;

import com.applyflow.dto.ApplicationRequest;
import com.applyflow.dto.ApplicationResponse;
import com.applyflow.entity.ApplicationStatus;
import com.applyflow.service.JobApplicationService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1/applications")
public class JobApplicationController {

    private final JobApplicationService service;

    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request,
                                                       Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @GetMapping
    public Page<ApplicationResponse> list(@RequestParam(required = false) ApplicationStatus status,
                                          @RequestParam(required = false) String search,
                                          @PageableDefault(size = 20) Pageable pageable,
                                          Principal principal) {
        return service.list(status, search, pageable, principal.getName());
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@PathVariable Long id, Principal principal) {
        return service.getById(id, principal.getName());
    }

    @PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable Long id,
                                      @Valid @RequestBody ApplicationRequest request,
                                      Principal principal) {
        return service.update(id, request, principal.getName());
    }

    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(@PathVariable Long id,
                                            @RequestParam ApplicationStatus status,
                                            Principal principal) {
        return service.updateStatus(id, status, principal.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Principal principal) {
        service.delete(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Streams all applications for the user as a CSV file.
     * GET /api/v1/applications/export.csv
     */
    @GetMapping("/export.csv")
    public void exportCsv(Principal principal, HttpServletResponse response) throws IOException {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=applications.csv");
        PrintWriter writer = response.getWriter();
        writer.println("id,companyName,jobTitle,location,employmentType,status,appliedDate,deadline,resumeVersionLabel,notes");
        // fetch up to 10 000 rows — enough for any realistic user
        Page<ApplicationResponse> page = service.list(null, null,
                Pageable.ofSize(10_000), principal.getName());
        for (ApplicationResponse a : page.getContent()) {
            writer.printf("%d,%s,%s,%s,%s,%s,%s,%s,%s,%s%n",
                    a.id(),
                    csv(a.companyName()), csv(a.jobTitle()), csv(a.location()),
                    csv(a.employmentType()), csv(a.status()),
                    a.appliedDate() != null ? a.appliedDate() : "",
                    a.deadline() != null ? a.deadline() : "",
                    csv(a.resumeVersionLabel()), csv(a.notes()));
        }
        writer.flush();
    }

    private static String csv(String value) {
        if (value == null) return "";
        // Wrap in quotes and escape internal quotes
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
