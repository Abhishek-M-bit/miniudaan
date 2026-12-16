package com.udaan.udaan_backend.service;

import com.udaan.udaan_backend.entity.OrganizationProfile;
import com.udaan.udaan_backend.repository.OrganizationProfileRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class OrganizationProfileService {

    private final OrganizationProfileRepository repository;

    public OrganizationProfileService(OrganizationProfileRepository repository) {
        this.repository = repository;
    }

    public OrganizationProfile getByOwnerEmail(String ownerEmail) {
        return repository.findByOwnerEmail(ownerEmail).orElse(null);
    }

    public OrganizationProfile upsertProfile(String ownerEmail, OrganizationProfile input) {
        OrganizationProfile profile = repository.findByOwnerEmail(ownerEmail)
                .orElseGet(OrganizationProfile::new);

        profile.setOwnerEmail(ownerEmail);
        profile.setOrganizationName(input.getOrganizationName());
        profile.setOrganizationType(input.getOrganizationType());
        profile.setDescription(input.getDescription());
        profile.setLocation(input.getLocation());
        profile.setWebsite(input.getWebsite());
        profile.setContactEmail(input.getContactEmail());
        profile.setUpdatedAt(LocalDateTime.now());

        return repository.save(profile);
    }
}
