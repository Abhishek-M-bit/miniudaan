package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.TalentDiscoveryResponse;
import com.udaan.udaan_backend.service.TalentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/talents")
public class TalentController {

    private final TalentService talentService;

    public TalentController(TalentService talentService) {
        this.talentService = talentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<Talent> createTalent(
            @Valid @RequestBody TalentRequest request,
            Authentication authentication) {

        Talent talent = toEntity(request);

        // Get the owner's email from the verified JWT.
        talent.setEmail(authentication.getName());

        Talent savedTalent = talentService.createTalent(talent);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedTalent);
    }

    @GetMapping
    public ResponseEntity<List<TalentDiscoveryResponse>> getAllTalents() {
        return ResponseEntity.ok(talentService.getAllTalentsForDiscovery());
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<List<Talent>> getMyTalents(
            Authentication authentication) {

        return ResponseEntity.ok(
                talentService.getMyTalents(authentication.getName())
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<Talent> updateTalent(
            @PathVariable Long id,
            @Valid @RequestBody TalentRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                talentService.updateTalent(
                        id, authentication.getName(), toEntity(request)
                )
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<Void> deleteTalent(
            @PathVariable Long id,
            Authentication authentication) {

        talentService.deleteTalent(id, authentication.getName());

        return ResponseEntity.noContent().build();
    }

    private Talent toEntity(TalentRequest request) {
        Talent talent = new Talent();
        talent.setTalentName(request.talentName().trim());
        talent.setDescription(request.description().trim());
        talent.setCategory(request.category().trim());
        talent.setAchievement(request.achievement() != null ? request.achievement().trim() : null);
        return talent;
    }

    public record TalentRequest(
            @NotBlank(message = "Talent name is required")
            String talentName,
            @NotBlank(message = "Description is required")
            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description,
            @NotBlank(message = "Category is required")
            String category,
            String achievement
    ) {}
}