package com.udaan.udaan_backend.repository;

import com.udaan.udaan_backend.entity.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OpportunityRepository
        extends JpaRepository<Opportunity, Long> {

    List<Opportunity> findByPostedBy(String postedBy);

    Optional<Opportunity> findByIdAndPostedBy(Long id, String postedBy);
}