package com.udaan.udaan_backend.service;

import com.udaan.udaan_backend.entity.Opportunity;
import com.udaan.udaan_backend.entity.SavedOpportunity;
import com.udaan.udaan_backend.repository.OpportunityRepository;
import com.udaan.udaan_backend.repository.SavedOpportunityRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SavedOpportunityService {

    private final SavedOpportunityRepository savedRepository;
    private final OpportunityRepository opportunityRepository;

    public SavedOpportunityService(
            SavedOpportunityRepository savedRepository,
            OpportunityRepository opportunityRepository) {
        this.savedRepository = savedRepository;
        this.opportunityRepository = opportunityRepository;
    }

    public SavedOpportunityView saveOpportunity(String singerEmail, Long opportunityId) {
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));

        SavedOpportunity saved = savedRepository
                .findByOpportunityIdAndSingerEmail(opportunityId, singerEmail)
                .orElseGet(() -> {
                    SavedOpportunity item = new SavedOpportunity();
                    item.setOpportunity(opportunity);
                    item.setSingerEmail(singerEmail);
                    item.setSavedAt(LocalDateTime.now());
                    return savedRepository.save(item);
                });

        return toView(saved);
    }

    public List<SavedOpportunityView> getSavedOpportunities(String singerEmail) {
        return savedRepository.findBySingerEmailOrderBySavedAtDesc(singerEmail).stream()
                .map(this::toView)
                .toList();
    }

    public void removeSavedOpportunity(String singerEmail, Long opportunityId) {
        SavedOpportunity saved = savedRepository
                .findByOpportunityIdAndSingerEmail(opportunityId, singerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Saved opportunity not found"));
        savedRepository.delete(saved);
    }

    private SavedOpportunityView toView(SavedOpportunity saved) {
        Opportunity opp = saved.getOpportunity();
        return new SavedOpportunityView(
                saved.getId(),
                opp.getId(),
                opp.getTitle(),
                opp.getDescription(),
                opp.getCategory(),
                opp.getEligibility(),
                opp.getLocation(),
                opp.getDeadline(),
                opp.getApplicationLink(),
                opp.getOrganizationName(),
                saved.getSavedAt()
        );
    }

    public record SavedOpportunityView(
            Long savedId,
            Long opportunityId,
            String title,
            String description,
            String category,
            String eligibility,
            String location,
            LocalDate deadline,
            String applicationLink,
            String organizationName,
            LocalDateTime savedAt
    ) {}
}
