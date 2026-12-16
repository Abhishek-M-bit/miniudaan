package com.udaan.udaan_backend.repository;

import com.udaan.udaan_backend.entity.SavedOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedOpportunityRepository extends JpaRepository<SavedOpportunity, Long> {

    List<SavedOpportunity> findBySingerEmailOrderBySavedAtDesc(String singerEmail);

    Optional<SavedOpportunity> findByOpportunityIdAndSingerEmail(Long opportunityId, String singerEmail);

    void deleteByOpportunityId(Long opportunityId);
}
