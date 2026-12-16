package com.udaan.udaan_backend.repository;

import com.udaan.udaan_backend.entity.OrganizationProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationProfileRepository extends JpaRepository<OrganizationProfile, Long> {

    Optional<OrganizationProfile> findByOwnerEmail(String ownerEmail);
}
