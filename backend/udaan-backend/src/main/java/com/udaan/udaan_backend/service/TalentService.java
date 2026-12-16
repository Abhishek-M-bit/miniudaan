package com.udaan.udaan_backend.service;

import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.entity.PortfolioMedia;
import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.TalentDiscoveryResponse;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.PortfolioMediaRepository;
import com.udaan.udaan_backend.repository.TalentRepository;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.service.storage.MediaStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TalentService {

    private static final String DEFAULT_CREATOR_NAME = "UDAAN Member";

    private final TalentRepository talentRepository;
    private final UserRepository userRepository;
    private final PortfolioMediaRepository portfolioMediaRepository;
    private final MediaStorageService mediaStorageService;

    public TalentService(TalentRepository talentRepository, UserRepository userRepository) {
        this(talentRepository, userRepository, null, null);
    }

    @Autowired
    public TalentService(
            TalentRepository talentRepository,
            UserRepository userRepository,
            PortfolioMediaRepository portfolioMediaRepository,
            MediaStorageService mediaStorageService) {
        this.talentRepository = talentRepository;
        this.userRepository = userRepository;
        this.portfolioMediaRepository = portfolioMediaRepository;
        this.mediaStorageService = mediaStorageService;
    }

    public Talent createTalent(Talent talent) {
        if (talent.getPortfolioPublic() == null) {
            talent.setPortfolioPublic(Boolean.TRUE);
        }
        return talentRepository.save(talent);
    }

    public List<Talent> getMyTalents(String email) {
        return talentRepository.findByEmail(email);
    }

    public List<TalentDiscoveryResponse> getAllTalentsForDiscovery() {
        List<Talent> talents = talentRepository.findAllEffectivePublic().stream()
                .filter(Talent::isEffectivePublic)
                .toList();

        Set<String> emails = talents.stream()
                .map(Talent::getEmail)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, String> namesByEmail = emails.isEmpty()
                ? Map.of()
                : userRepository.findByEmailIn(emails).stream()
                        .filter(user -> user.getEmail() != null && user.getFullName() != null)
                        .collect(Collectors.toMap(
                                User::getEmail,
                                User::getFullName,
                                (existing, replacement) -> existing
                        ));

        Map<Long, long[]> mediaCounts = loadMediaCounts(talents);

        return talents.stream()
                .map(talent -> {
                    long[] counts = talent.getId() != null
                            ? mediaCounts.getOrDefault(talent.getId(), new long[]{0L, 0L})
                            : new long[]{0L, 0L};
                    boolean hasPhoto = talent.getProfilePhotoStorageKey() != null
                            && !talent.getProfilePhotoStorageKey().isBlank();
                    String photoUrl = hasPhoto
                            ? "/api/talents/" + talent.getId() + "/portfolio/photo"
                            : null;

                    return new TalentDiscoveryResponse(
                            talent.getId(),
                            talent.getTalentName(),
                            talent.getDescription(),
                            talent.getCategory(),
                            talent.getAchievement(),
                            namesByEmail.getOrDefault(talent.getEmail(), DEFAULT_CREATOR_NAME),
                            talent.getCity(),
                            talent.getHeadline(),
                            talent.getGenres() != null && !talent.getGenres().isBlank()
                                    ? talent.getGenres()
                                    : talent.getCategory(),
                            talent.getLanguages(),
                            talent.getVocalStyle() != null && !talent.getVocalStyle().isBlank()
                                    ? talent.getVocalStyle()
                                    : talent.getTalentName(),
                            talent.getExperienceLevel() != null ? talent.getExperienceLevel().name() : null,
                            talent.getAvailability() != null ? talent.getAvailability().name() : null,
                            hasPhoto,
                            photoUrl,
                            counts[0],
                            counts[1]
                    );
                })
                .toList();
    }

    public Talent updateTalent(Long id, String email, Talent updatedTalent) {
        Talent talent = findOwnedTalent(id, email);

        talent.setTalentName(updatedTalent.getTalentName());
        talent.setDescription(updatedTalent.getDescription());
        talent.setCategory(updatedTalent.getCategory());
        talent.setAchievement(updatedTalent.getAchievement());

        return talentRepository.save(talent);
    }

    @Transactional
    public void deleteTalent(Long id, String email) {
        Talent talent = findOwnedTalent(id, email);
        List<PortfolioMedia> mediaItems = portfolioMediaRepository != null
                ? portfolioMediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(id)
                : List.of();

        List<String> keysToDelete = new ArrayList<>();
        for (PortfolioMedia item : mediaItems) {
            if (item.getStorageKey() != null && !item.getStorageKey().isBlank()) {
                keysToDelete.add(item.getStorageKey());
            }
        }
        if (talent.getProfilePhotoStorageKey() != null && !talent.getProfilePhotoStorageKey().isBlank()) {
            keysToDelete.add(talent.getProfilePhotoStorageKey());
        }

        if (portfolioMediaRepository != null) {
            portfolioMediaRepository.deleteByTalentId(id);
        }
        talentRepository.delete(talent);

        scheduleFileCleanupAfterCommit(keysToDelete);
    }

    private void scheduleFileCleanupAfterCommit(List<String> keysToDelete) {
        if (mediaStorageService == null || keysToDelete.isEmpty()) {
            return;
        }
        Runnable cleanupTask = () -> {
            for (String key : keysToDelete) {
                try {
                    mediaStorageService.deleteIfExists(key);
                } catch (RuntimeException ignored) {
                    // Best-effort cleanup after DB delete commit; never corrupt transaction result.
                }
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cleanupTask.run();
                }
            });
        } else {
            cleanupTask.run();
        }
    }

    public Talent findOwnedTalent(Long id, String email) {
        Talent talent = talentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Talent not found"));

        if (email == null || !email.equals(talent.getEmail())) {
            throw new ForbiddenOperationException(
                    "You do not have permission to modify this talent"
            );
        }

        return talent;
    }

    private Map<Long, long[]> loadMediaCounts(List<Talent> talents) {
        if (portfolioMediaRepository == null || talents.isEmpty()) {
            return Map.of();
        }
        List<Long> talentIds = talents.stream()
                .map(Talent::getId)
                .filter(Objects::nonNull)
                .toList();
        if (talentIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, long[]> counts = new HashMap<>();
        for (Object[] row : portfolioMediaRepository.countByTalentIdsGroupedByType(talentIds)) {
            Long talentId = (Long) row[0];
            MediaType type = (MediaType) row[1];
            long count = ((Number) row[2]).longValue();
            long[] bucket = counts.computeIfAbsent(talentId, ignored -> new long[]{0L, 0L});
            if (type == MediaType.AUDIO) {
                bucket[0] = count;
            } else if (type == MediaType.VIDEO) {
                bucket[1] = count;
            }
        }
        return counts;
    }
}