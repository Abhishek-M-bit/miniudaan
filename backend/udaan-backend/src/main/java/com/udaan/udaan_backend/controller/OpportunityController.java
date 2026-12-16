package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.entity.Opportunity;
import com.udaan.udaan_backend.service.OpportunityService;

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
@RequestMapping("/api/opportunities")
public class OpportunityController {

    private final OpportunityService service;

    public OpportunityController(OpportunityService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Opportunity> create(
            @Valid @RequestBody OpportunityRequest request,
            Authentication authentication) {

        Opportunity opportunity = toEntity(request);
        opportunity.setPostedBy(authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createOpportunity(opportunity));
    }

    @GetMapping
    public ResponseEntity<List<Opportunity>> getAll() {
        return ResponseEntity.ok(service.getAllOpportunities());
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<Opportunity>> getMine(
            Authentication authentication) {
        return ResponseEntity.ok(
                service.getMyOpportunities(authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Opportunity> update(
            @PathVariable Long id,
            @Valid @RequestBody OpportunityRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(service.updateOpportunity(
                id, authentication.getName(), toEntity(request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            Authentication authentication) {

        service.deleteOpportunity(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    private Opportunity toEntity(OpportunityRequest request) {
        Opportunity opportunity = new Opportunity();
        opportunity.setTitle(request.title().trim());
        opportunity.setDescription(request.description().trim());
        opportunity.setCategory(request.category().trim());
        opportunity.setEligibility(request.eligibility().trim());
        opportunity.setLocation(request.location().trim());
        opportunity.setDeadline(request.deadline());
        opportunity.setApplicationLink(request.applicationLink().trim());
        opportunity.setOrganizationName(request.organizationName().trim());
        return opportunity;
    }

    public record OpportunityRequest(
            @NotBlank(message = "Title is required")
            String title,
            @NotBlank(message = "Description is required")
            @Size(max = 2000, message = "Description must be at most 2000 characters")
            String description,
            @NotBlank(message = "Category is required")
            String category,
            @NotBlank(message = "Eligibility is required")
            String eligibility,
            @NotBlank(message = "Location is required")
            String location,
            @NotNull(message = "Deadline is required")
            java.time.LocalDate deadline,
            @NotBlank(message = "Application link is required")
            String applicationLink,
            @NotBlank(message = "Organization name is required")
            String organizationName
    ) {}
}