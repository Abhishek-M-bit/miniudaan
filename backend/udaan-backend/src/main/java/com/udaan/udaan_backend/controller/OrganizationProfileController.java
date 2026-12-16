package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.entity.OrganizationProfile;
import com.udaan.udaan_backend.service.OrganizationProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/organization")
public class OrganizationProfileController {

    private final OrganizationProfileService service;

    public OrganizationProfileController(OrganizationProfileService service) {
        this.service = service;
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizationProfileResponse> getProfile(Authentication authentication) {
        OrganizationProfile profile = service.getByOwnerEmail(authentication.getName());
        if (profile == null) {
            return ResponseEntity.ok(new OrganizationProfileResponse(
                    null, "", "", "", "", "", authentication.getName(), null, false
            ));
        }
        return ResponseEntity.ok(toResponse(profile));
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizationProfileResponse> upsertProfile(
            @Valid @RequestBody OrganizationProfileRequest request,
            Authentication authentication) {

        OrganizationProfile input = new OrganizationProfile();
        input.setOrganizationName(request.organizationName().trim());
        input.setOrganizationType(trimOrNull(request.organizationType()));
        input.setDescription(trimOrNull(request.description()));
        input.setLocation(trimOrNull(request.location()));
        input.setWebsite(trimOrNull(request.website()));
        input.setContactEmail(trimOrNull(request.contactEmail()));

        OrganizationProfile saved = service.upsertProfile(authentication.getName(), input);
        return ResponseEntity.ok(toResponse(saved));
    }

    private OrganizationProfileResponse toResponse(OrganizationProfile profile) {
        return new OrganizationProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getOrganizationType(),
                profile.getDescription(),
                profile.getLocation(),
                profile.getWebsite(),
                profile.getContactEmail(),
                profile.getUpdatedAt(),
                true
        );
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    public record OrganizationProfileRequest(
            @NotBlank(message = "Organization name is required")
            String organizationName,
            String organizationType,
            @Size(max = 2000, message = "Description must be at most 2000 characters")
            String description,
            String location,
            String website,
            @Email(message = "Please enter a valid contact email")
            String contactEmail
    ) {}

    public record OrganizationProfileResponse(
            Long id,
            String organizationName,
            String organizationType,
            String description,
            String location,
            String website,
            String contactEmail,
            LocalDateTime updatedAt,
            boolean configured
    ) {}
}
