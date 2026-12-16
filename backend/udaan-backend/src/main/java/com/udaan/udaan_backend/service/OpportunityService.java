package com.udaan.udaan_backend.service;

import com.udaan.udaan_backend.entity.Opportunity;
import com.udaan.udaan_backend.repository.OpportunityApplicationRepository;
import com.udaan.udaan_backend.repository.OpportunityRepository;
import com.udaan.udaan_backend.repository.SavedOpportunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OpportunityService {

    private final OpportunityRepository repository;
    private final OpportunityApplicationRepository applicationRepository;
    private final SavedOpportunityRepository savedOpportunityRepository;

    public OpportunityService(
            OpportunityRepository repository,
            OpportunityApplicationRepository applicationRepository,
            SavedOpportunityRepository savedOpportunityRepository) {
        this.repository = repository;
        this.applicationRepository = applicationRepository;
        this.savedOpportunityRepository = savedOpportunityRepository;
    }

    public Opportunity createOpportunity(Opportunity opportunity) {
        return repository.save(opportunity);
    }

    public List<Opportunity> getAllOpportunities() {
        return repository.findAll();
    }

    public List<Opportunity> getMyOpportunities(String email) {
        return repository.findByPostedBy(email);
    }

    public Opportunity updateOpportunity(
            Long id, String email, Opportunity updated) {

        Opportunity existing = findOwnedOpportunity(id, email);

        existing.setTitle(updated.getTitle());
        existing.setDescription(updated.getDescription());
        existing.setCategory(updated.getCategory());
        existing.setEligibility(updated.getEligibility());
        existing.setLocation(updated.getLocation());
        existing.setDeadline(updated.getDeadline());
        existing.setApplicationLink(updated.getApplicationLink());
        existing.setOrganizationName(updated.getOrganizationName());

        return repository.save(existing);
    }

    @Transactional
    public void deleteOpportunity(Long id, String email) {
        Opportunity existing = findOwnedOpportunity(id, email);
        applicationRepository.deleteByOpportunityId(id);
        savedOpportunityRepository.deleteByOpportunityId(id);
        repository.delete(existing);
    }

    private Opportunity findOwnedOpportunity(Long id, String email) {
        Opportunity existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));

        if (email == null || !email.equals(existing.getPostedBy())) {
            throw new ForbiddenOperationException(
                    "You do not have permission to modify this opportunity"
            );
        }

        return existing;
    }
}