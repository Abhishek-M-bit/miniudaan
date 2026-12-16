package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.service.SavedOpportunityService;
import com.udaan.udaan_backend.service.SavedOpportunityService.SavedOpportunityView;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/saved-opportunities")
public class SavedOpportunityController {

    private final SavedOpportunityService service;

    public SavedOpportunityController(SavedOpportunityService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<List<SavedOpportunityView>> getSaved(Authentication authentication) {
        return ResponseEntity.ok(service.getSavedOpportunities(authentication.getName()));
    }

    @PostMapping("/{opportunityId}")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<SavedOpportunityView> save(
            @PathVariable Long opportunityId,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.saveOpportunity(authentication.getName(), opportunityId));
    }

    @DeleteMapping("/{opportunityId}")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<Void> unsave(
            @PathVariable Long opportunityId,
            Authentication authentication) {
        service.removeSavedOpportunity(authentication.getName(), opportunityId);
        return ResponseEntity.noContent().build();
    }
}
