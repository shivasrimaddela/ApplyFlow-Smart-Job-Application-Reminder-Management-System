package com.applyflow.controller;

import com.applyflow.dto.ApplicationRequest;
import com.applyflow.dto.ApplicationResponse;
import com.applyflow.entity.ApplicationStatus;
import com.applyflow.service.JobApplicationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
}
