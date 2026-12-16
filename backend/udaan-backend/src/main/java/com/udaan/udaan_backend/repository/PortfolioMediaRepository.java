package com.udaan.udaan_backend.repository;

import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.entity.PortfolioMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PortfolioMediaRepository extends JpaRepository<PortfolioMedia, Long> {

    List<PortfolioMedia> findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(Long talentId);

    Optional<PortfolioMedia> findByIdAndTalentId(Long id, Long talentId);

    void deleteByTalentId(Long talentId);

    @Query("""
            select pm.talent.id, pm.mediaType, count(pm)
            from PortfolioMedia pm
            where pm.talent.id in :talentIds
            group by pm.talent.id, pm.mediaType
            """)
    List<Object[]> countByTalentIdsGroupedByType(@Param("talentIds") Collection<Long> talentIds);

    long countByTalentIdAndMediaType(Long talentId, MediaType mediaType);
}
