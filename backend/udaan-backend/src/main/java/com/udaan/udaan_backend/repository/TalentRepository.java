package com.udaan.udaan_backend.repository;

import com.udaan.udaan_backend.entity.Talent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface TalentRepository extends JpaRepository<Talent, Long> {

    List<Talent> findByEmail(String email);

    Optional<Talent> findByIdAndEmail(Long id, String email);

    @Query("SELECT t FROM Talent t WHERE t.portfolioPublic IS NULL OR t.portfolioPublic = true")
    List<Talent> findAllEffectivePublic();
}