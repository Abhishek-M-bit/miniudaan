package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.service.ApplicationService;
import com.udaan.udaan_backend.service.ApplicationService.OrganizerApplicationView;
import com.udaan.udaan_backend.service.ApplicationService.SingerApplicationView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<SingerApplicationView> apply(
            @Valid @RequestBody ApplyRequest request,
            Authentication authentication) {

        SingerApplicationView created = applicationService.applyForOpportunity(
                authentication.getName(),
                request.opportunityId(),
                request.talentId(),
                request.sampleLink(),
                request.message()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<List<SingerApplicationView>> getMyApplications(Authentication authentication) {
        return ResponseEntity.ok(applicationService.getSingerApplications(authentication.getName()));
    }

    @PutMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<SingerApplicationView> withdrawApplication(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(applicationService.withdrawApplication(id, authentication.getName()));
    }

    @GetMapping("/received")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<OrganizerApplicationView>> getReceivedApplications(
            @RequestParam(required = false) Long opportunityId,
            Authentication authentication) {
        return ResponseEntity.ok(
                applicationService.getReceivedApplications(authentication.getName(), opportunityId)
        );
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizerApplicationView> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                applicationService.updateApplicationStatus(id, authentication.getName(), request.status())
        );
    }

    public record ApplyRequest(
            @NotNull(message = "Opportunity id is required")
            Long opportunityId,
            Long talentId,
            @Size(max = 500, message = "Sample link must be at most 500 characters")
            String sampleLink,
            @NotBlank(message = "Please include a short note about your singing fit")
            @Size(max = 1500, message = "Message must be at most 1500 characters")
            String message
    ) {}

    public record UpdateStatusRequest(
            @NotBlank(message = "Status is required")
            String status
    ) {}
}
