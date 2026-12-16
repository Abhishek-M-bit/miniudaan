package com.udaan.udaan_backend.repository;

import com.udaan.udaan_backend.entity.OpportunityApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OpportunityApplicationRepository extends JpaRepository<OpportunityApplication, Long> {

    List<OpportunityApplication> findBySingerEmailOrderByAppliedAtDesc(String singerEmail);

    List<OpportunityApplication> findByOpportunityPostedByOrderByAppliedAtDesc(String postedBy);

    Optional<OpportunityApplication> findByOpportunityIdAndSingerEmail(Long opportunityId, String singerEmail);

    void deleteByOpportunityId(Long opportunityId);
}
