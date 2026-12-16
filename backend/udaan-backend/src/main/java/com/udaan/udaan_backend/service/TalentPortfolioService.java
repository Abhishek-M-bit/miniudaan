package com.udaan.udaan_backend.service;

import com.udaan.udaan_backend.entity.AvailabilityStatus;
import com.udaan.udaan_backend.entity.ExperienceLevel;
import com.udaan.udaan_backend.entity.MediaSourceType;
import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.entity.PortfolioMedia;
import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.PortfolioMediaRepository;
import com.udaan.udaan_backend.repository.TalentRepository;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.service.storage.MediaStorageService;
import com.udaan.udaan_backend.service.storage.MediaValidationService;
import com.udaan.udaan_backend.service.storage.MediaValidationService.ValidatedUpload;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TalentPortfolioService {

    private static final String DEFAULT_SINGER_NAME = "UDAAN Singer";

    private final TalentRepository talentRepository;
    private final PortfolioMediaRepository mediaRepository;
    private final UserRepository userRepository;
    private final MediaStorageService storageService;
    private final MediaValidationService validationService;

    public TalentPortfolioService(
            TalentRepository talentRepository,
            PortfolioMediaRepository mediaRepository,
            UserRepository userRepository,
            MediaStorageService storageService,
            MediaValidationService validationService) {
        this.talentRepository = talentRepository;
        this.mediaRepository = mediaRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.validationService = validationService;
    }

    public PrivatePortfolioResponse getPrivatePortfolio(Long talentId, String singerEmail) {
        Talent talent = findOwnedTalent(talentId, singerEmail);
        List<PortfolioMediaResponse> media = listMediaResponses(talentId);
        return toPrivateResponse(talent, resolveCreatorName(talent), media);
    }

    public PrivatePortfolioResponse updatePortfolio(
            Long talentId,
            String singerEmail,
            UpdatePortfolioCommand command) {
        Talent talent = findOwnedTalent(talentId, singerEmail);

        if (command.vocalStyle() != null && !command.vocalStyle().isBlank()) {
            talent.setVocalStyle(command.vocalStyle().trim());
            talent.setTalentName(command.vocalStyle().trim());
        } else if (command.talentName() != null && !command.talentName().isBlank()) {
            talent.setTalentName(command.talentName().trim());
            talent.setVocalStyle(command.talentName().trim());
        }

        String primaryGenre = extractPrimaryGenre(command.genres(), command.category());
        if (command.genres() != null) {
            talent.setGenres(trimOrNull(command.genres()));
        }
        if (primaryGenre != null) {
            talent.setCategory(primaryGenre);
        }

        if (command.about() != null) {
            String aboutTrimmed = trimOrNull(command.about());
            talent.setAbout(aboutTrimmed);
            if (aboutTrimmed != null) {
                talent.setDescription(
                        aboutTrimmed.length() > 1000 ? aboutTrimmed.substring(0, 1000) : aboutTrimmed
                );
            }
        } else if (command.description() != null && !command.description().isBlank()) {
            talent.setDescription(command.description().trim());
        }

        talent.setCity(trimOrNull(command.city()));
        talent.setHeadline(trimOrNull(command.headline()));
        talent.setLanguages(trimOrNull(command.languages()));
        talent.setExperienceLevel(parseExperienceLevel(command.experienceLevel()));
        talent.setExperienceSummary(trimOrNull(command.experienceSummary()));
        talent.setAchievement(trimOrNull(command.achievement()));
        talent.setAvailability(parseAvailability(command.availability()));

        if (command.portfolioPublic() != null) {
            talent.setPortfolioPublic(command.portfolioPublic());
        } else if (talent.getPortfolioPublic() == null) {
            talent.setPortfolioPublic(Boolean.TRUE);
        }

        talent.setPortfolioUpdatedAt(LocalDateTime.now());
        Talent saved = talentRepository.save(talent);

        return toPrivateResponse(saved, resolveCreatorName(saved), listMediaResponses(talentId));
    }

    public PrivatePortfolioResponse updateVisibility(Long talentId, String singerEmail, boolean isPublic) {
        Talent talent = findOwnedTalent(talentId, singerEmail);
        talent.setPortfolioPublic(isPublic);
        talent.setPortfolioUpdatedAt(LocalDateTime.now());
        Talent saved = talentRepository.save(talent);
        return toPrivateResponse(saved, resolveCreatorName(saved), listMediaResponses(talentId));
    }

    public PublicPortfolioResponse getPublicPortfolio(Long talentId, String requesterEmail) {
        Talent talent = findAccessibleTalent(talentId, requesterEmail);
        boolean isOwner = requesterEmail != null && requesterEmail.equals(talent.getEmail());
        List<PortfolioMediaResponse> media = listMediaResponses(talentId, isOwner);
        return toPublicResponse(talent, resolveCreatorName(talent), media);
    }

    @Transactional
    public PrivatePortfolioResponse uploadProfilePhoto(Long talentId, String singerEmail, MultipartFile file) {
        Talent talent = findOwnedTalent(talentId, singerEmail);
        ValidatedUpload validated = validationService.validatePhotoUpload(file);

        String previousKey = talent.getProfilePhotoStorageKey();
        String newKey = storageService.store(file, "photos", validated.canonicalExtension());
        registerRollbackCleanup(newKey);

        try {
            talent.setProfilePhotoStorageKey(newKey);
            talent.setProfilePhotoFilename(validated.displayFilename());
            talent.setProfilePhotoContentType(validated.canonicalContentType());
            talent.setProfilePhotoSize(validated.fileSize());
            talent.setPortfolioUpdatedAt(LocalDateTime.now());
            Talent saved = talentRepository.save(talent);

            if (previousKey != null && !previousKey.equals(newKey)) {
                runAfterCommitOrImmediately(() -> safeDeleteQuietly(previousKey));
            }
            return toPrivateResponse(saved, resolveCreatorName(saved), listMediaResponses(talentId));
        } catch (RuntimeException ex) {
            safeDeleteQuietly(newKey);
            throw ex;
        }
    }

    @Transactional
    public PrivatePortfolioResponse deleteProfilePhoto(Long talentId, String singerEmail) {
        Talent talent = findOwnedTalent(talentId, singerEmail);
        String existingKey = talent.getProfilePhotoStorageKey();

        talent.setProfilePhotoStorageKey(null);
        talent.setProfilePhotoFilename(null);
        talent.setProfilePhotoContentType(null);
        talent.setProfilePhotoSize(null);
        talent.setPortfolioUpdatedAt(LocalDateTime.now());
        Talent saved = talentRepository.save(talent);

        if (existingKey != null && !existingKey.isBlank()) {
            runAfterCommitOrImmediately(() -> safeDeleteQuietly(existingKey));
        }
        return toPrivateResponse(saved, resolveCreatorName(saved), listMediaResponses(talentId));
    }

    public LoadedMediaResource loadProfilePhoto(Long talentId, String requesterEmail) {
        Talent talent = findAccessibleTalent(talentId, requesterEmail);
        String storageKey = talent.getProfilePhotoStorageKey();
        if (storageKey == null || storageKey.isBlank()) {
            throw new ResourceNotFoundException("Profile photo not found");
        }
        Resource resource = storageService.loadAsResource(storageKey);
        String contentType = talent.getProfilePhotoContentType() != null
                ? talent.getProfilePhotoContentType()
                : "image/jpeg";
        String filename = talent.getProfilePhotoFilename() != null
                ? talent.getProfilePhotoFilename()
                : "singer-photo";
        long size = talent.getProfilePhotoSize() != null ? talent.getProfilePhotoSize() : -1L;
        return new LoadedMediaResource(resource, contentType, filename, size);
    }

    public List<PortfolioMediaResponse> getOwnedMedia(Long talentId, String singerEmail) {
        findOwnedTalent(talentId, singerEmail);
        return listMediaResponses(talentId);
    }

    @Transactional
    public PortfolioMediaResponse uploadMedia(
            Long talentId,
            String singerEmail,
            MultipartFile file,
            MediaType mediaType,
            String title,
            String description,
            boolean featured,
            Integer durationSeconds) {
        Talent talent = findOwnedTalent(talentId, singerEmail);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Recording title is required");
        }

        ValidatedUpload validated = validationService.validateMediaUpload(file, mediaType);
        String folder = mediaType == MediaType.AUDIO ? "audio" : "video";
        String storageKey = storageService.store(file, folder, validated.canonicalExtension());
        registerRollbackCleanup(storageKey);

        try {
            if (featured) {
                clearFeaturedForType(talentId, mediaType);
            }

            List<PortfolioMedia> existing = mediaRepository
                    .findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId);
            int nextOrder = existing.stream()
                    .filter(m -> m.getMediaType() == mediaType)
                    .mapToInt(PortfolioMedia::getDisplayOrder)
                    .max()
                    .orElse(-1) + 1;

            PortfolioMedia media = new PortfolioMedia();
            media.setTalent(talent);
            media.setOwnerEmail(singerEmail);
            media.setMediaType(mediaType);
            media.setSourceType(MediaSourceType.UPLOAD);
            media.setTitle(title.trim());
            media.setDescription(trimOrNull(description));
            media.setStorageKey(storageKey);
            media.setOriginalFilename(validated.displayFilename());
            media.setFileSize(validated.fileSize());
            media.setContentType(validated.canonicalContentType());
            media.setDurationSeconds(durationSeconds != null && durationSeconds >= 0 ? durationSeconds : null);
            media.setFeatured(featured);
            media.setDisplayOrder(nextOrder);
            media.setUploadedAt(LocalDateTime.now());

            PortfolioMedia saved = mediaRepository.save(media);
            return toMediaResponse(saved);
        } catch (RuntimeException ex) {
            safeDeleteQuietly(storageKey);
            throw ex;
        }
    }

    public PortfolioMediaResponse addExternalVideo(
            Long talentId,
            String singerEmail,
            String title,
            String description,
            String externalUrl,
            boolean featured) {
        Talent talent = findOwnedTalent(talentId, singerEmail);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Video title is required");
        }
        String validatedUrl = validationService.validateExternalVideoUrl(externalUrl);

        if (featured) {
            clearFeaturedForType(talentId, MediaType.VIDEO);
        }

        List<PortfolioMedia> existing = mediaRepository
                .findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId);
        int nextOrder = existing.stream()
                .filter(m -> m.getMediaType() == MediaType.VIDEO)
                .mapToInt(PortfolioMedia::getDisplayOrder)
                .max()
                .orElse(-1) + 1;

        PortfolioMedia media = new PortfolioMedia();
        media.setTalent(talent);
        media.setOwnerEmail(singerEmail);
        media.setMediaType(MediaType.VIDEO);
        media.setSourceType(MediaSourceType.EXTERNAL_URL);
        media.setTitle(title.trim());
        media.setDescription(trimOrNull(description));
        media.setExternalUrl(validatedUrl);
        media.setFeatured(featured);
        media.setDisplayOrder(nextOrder);
        media.setUploadedAt(LocalDateTime.now());

        return toMediaResponse(mediaRepository.save(media));
    }

    public PortfolioMediaResponse updateMedia(
            Long talentId,
            Long mediaId,
            String singerEmail,
            String title,
            String description,
            Boolean featured,
            Integer displayOrder) {
        findOwnedTalent(talentId, singerEmail);
        PortfolioMedia media = findOwnedMedia(talentId, mediaId, singerEmail);

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Media title is required");
        }
        media.setTitle(title.trim());
        media.setDescription(trimOrNull(description));

        if (featured != null) {
            if (Boolean.TRUE.equals(featured)) {
                clearFeaturedForType(talentId, media.getMediaType());
            }
            media.setFeatured(featured);
        }
        if (displayOrder != null && displayOrder >= 0) {
            media.setDisplayOrder(displayOrder);
        }

        return toMediaResponse(mediaRepository.save(media));
    }

    public PortfolioMediaResponse setFeaturedMedia(
            Long talentId,
            Long mediaId,
            String singerEmail,
            boolean featured) {
        findOwnedTalent(talentId, singerEmail);
        PortfolioMedia media = findOwnedMedia(talentId, mediaId, singerEmail);

        if (featured) {
            clearFeaturedForType(talentId, media.getMediaType());
        }
        media.setFeatured(featured);
        return toMediaResponse(mediaRepository.save(media));
    }

    @Transactional
    public List<PortfolioMediaResponse> reorderMedia(
            Long talentId,
            String singerEmail,
            List<Long> orderedMediaIds) {
        findOwnedTalent(talentId, singerEmail);
        if (orderedMediaIds == null || orderedMediaIds.isEmpty()) {
            return listMediaResponses(talentId);
        }

        List<PortfolioMedia> existing = mediaRepository
                .findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId);
        Map<Long, PortfolioMedia> byId = new HashMap<>();
        for (PortfolioMedia item : existing) {
            byId.put(item.getId(), item);
        }

        int order = 0;
        for (Long mediaId : orderedMediaIds) {
            PortfolioMedia item = byId.get(mediaId);
            if (item == null) {
                throw new ResourceNotFoundException("Media item not found in this portfolio");
            }
            item.setDisplayOrder(order++);
        }
        mediaRepository.saveAll(existing);
        return listMediaResponses(talentId);
    }

    @Transactional
    public void deleteMedia(Long talentId, Long mediaId, String singerEmail) {
        findOwnedTalent(talentId, singerEmail);
        PortfolioMedia media = findOwnedMedia(talentId, mediaId, singerEmail);
        String storageKey = media.getStorageKey();

        mediaRepository.delete(media);
        if (storageKey != null && !storageKey.isBlank()) {
            runAfterCommitOrImmediately(() -> safeDeleteQuietly(storageKey));
        }
    }

    public LoadedMediaResource loadMediaStream(Long talentId, Long mediaId, String requesterEmail) {
        findAccessibleTalent(talentId, requesterEmail);
        PortfolioMedia media = mediaRepository.findByIdAndTalentId(mediaId, talentId)
                .orElseThrow(() -> new ResourceNotFoundException("Media item not found"));

        if (media.getSourceType() != MediaSourceType.UPLOAD || media.getStorageKey() == null) {
            throw new IllegalArgumentException("This media item does not have a hosted file stream");
        }

        Resource resource = storageService.loadAsResource(media.getStorageKey());
        String contentType = media.getContentType() != null
                ? media.getContentType()
                : "application/octet-stream";
        String filename = media.getOriginalFilename() != null
                ? media.getOriginalFilename()
                : "media";
        long size = media.getFileSize() != null ? media.getFileSize() : -1L;

        return new LoadedMediaResource(resource, contentType, filename, size);
    }

    public MediaStreamInfo getMediaStreamInfo(Long talentId, Long mediaId, String requesterEmail) {
        findAccessibleTalent(talentId, requesterEmail);
        PortfolioMedia media = mediaRepository.findByIdAndTalentId(mediaId, talentId)
                .orElseThrow(() -> new ResourceNotFoundException("Media item not found"));

        if (media.getSourceType() != MediaSourceType.UPLOAD || media.getStorageKey() == null) {
            throw new IllegalArgumentException("This media item does not have a hosted file stream");
        }

        long size;
        if (media.getFileSize() != null && media.getFileSize() >= 0) {
            size = media.getFileSize();
        } else {
            try {
                size = storageService.loadAsResource(media.getStorageKey()).contentLength();
            } catch (Exception ex) {
                size = -1L;
            }
        }
        String contentType = media.getContentType() != null
                ? media.getContentType()
                : "application/octet-stream";
        String filename = media.getOriginalFilename() != null
                ? media.getOriginalFilename()
                : "media";

        return new MediaStreamInfo(contentType, filename, size);
    }

    public LoadedMediaResource loadMediaStreamRange(
            Long talentId,
            Long mediaId,
            String requesterEmail,
            long start,
            long end) {
        findAccessibleTalent(talentId, requesterEmail);
        PortfolioMedia media = mediaRepository.findByIdAndTalentId(mediaId, talentId)
                .orElseThrow(() -> new ResourceNotFoundException("Media item not found"));

        if (media.getSourceType() != MediaSourceType.UPLOAD || media.getStorageKey() == null) {
            throw new IllegalArgumentException("This media item does not have a hosted file stream");
        }

        Resource resource = storageService.loadRangeAsResource(media.getStorageKey(), start, end);
        String contentType = media.getContentType() != null
                ? media.getContentType()
                : "application/octet-stream";
        String filename = media.getOriginalFilename() != null
                ? media.getOriginalFilename()
                : "media";

        return new LoadedMediaResource(resource, contentType, filename, Math.max(0L, end - start + 1));
    }

    private void clearFeaturedForType(Long talentId, MediaType mediaType) {
        List<PortfolioMedia> existing = mediaRepository
                .findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId);
        boolean changed = false;
        for (PortfolioMedia item : existing) {
            if (item.getMediaType() == mediaType && item.isFeatured()) {
                item.setFeatured(false);
                changed = true;
            }
        }
        if (changed) {
            mediaRepository.saveAll(existing);
        }
    }

    private Talent findOwnedTalent(Long talentId, String singerEmail) {
        Talent talent = talentRepository.findById(talentId)
                .orElseThrow(() -> new ResourceNotFoundException("Singing profile not found"));
        if (singerEmail == null || !singerEmail.equals(talent.getEmail())) {
            throw new ForbiddenOperationException("You do not have permission to access this portfolio");
        }
        return talent;
    }

    private Talent findAccessibleTalent(Long talentId, String requesterEmail) {
        Talent talent = talentRepository.findById(talentId)
                .orElseThrow(() -> new ResourceNotFoundException("Singer portfolio not found"));

        boolean isOwner = requesterEmail != null && requesterEmail.equals(talent.getEmail());
        if (!talent.isEffectivePublic() && !isOwner) {
            throw new ForbiddenOperationException("This singer portfolio is private");
        }
        return talent;
    }

    private PortfolioMedia findOwnedMedia(Long talentId, Long mediaId, String singerEmail) {
        PortfolioMedia media = mediaRepository.findByIdAndTalentId(mediaId, talentId)
                .orElseThrow(() -> new ResourceNotFoundException("Media item not found"));
        if (singerEmail == null || !singerEmail.equals(media.getOwnerEmail())) {
            throw new ForbiddenOperationException("You do not have permission to modify this media item");
        }
        return media;
    }

    private String resolveCreatorName(Talent talent) {
        if (talent.getEmail() == null) {
            return DEFAULT_SINGER_NAME;
        }
        return userRepository.findByEmail(talent.getEmail())
                .map(User::getFullName)
                .filter(name -> name != null && !name.isBlank())
                .orElse(DEFAULT_SINGER_NAME);
    }

    private List<PortfolioMediaResponse> listMediaResponses(Long talentId) {
        return listMediaResponses(talentId, true);
    }

    private List<PortfolioMediaResponse> listMediaResponses(Long talentId, boolean includeOriginalFilename) {
        return mediaRepository
                .findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId)
                .stream()
                .map(item -> toMediaResponse(item, includeOriginalFilename))
                .toList();
    }

    private PortfolioMediaResponse toMediaResponse(PortfolioMedia media) {
        return toMediaResponse(media, true);
    }

    private PortfolioMediaResponse toMediaResponse(PortfolioMedia media, boolean includeOriginalFilename) {
        Long talentId = media.getTalent().getId();
        String streamUrl = media.getSourceType() == MediaSourceType.UPLOAD
                ? "/api/talents/" + talentId + "/portfolio/media/" + media.getId() + "/stream"
                : null;

        return new PortfolioMediaResponse(
                media.getId(),
                talentId,
                media.getMediaType().name(),
                media.getSourceType().name(),
                media.getTitle(),
                media.getDescription(),
                media.getExternalUrl(),
                includeOriginalFilename ? media.getOriginalFilename() : null,
                media.getFileSize(),
                media.getContentType(),
                media.getDurationSeconds(),
                media.isFeatured(),
                media.getDisplayOrder(),
                media.getUploadedAt(),
                streamUrl
        );
    }

    private void runAfterCommitOrImmediately(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void registerRollbackCleanup(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        safeDeleteQuietly(storageKey);
                    }
                }
            });
        }
    }

    private void safeDeleteQuietly(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            storageService.deleteIfExists(storageKey);
        } catch (RuntimeException ignored) {
            // Storage cleanup failure should not overwrite primary persistence errors.
        }
    }

    private PrivatePortfolioResponse toPrivateResponse(
            Talent talent,
            String creatorName,
            List<PortfolioMediaResponse> media) {
        boolean hasPhoto = talent.getProfilePhotoStorageKey() != null
                && !talent.getProfilePhotoStorageKey().isBlank();
        String photoUrl = hasPhoto ? "/api/talents/" + talent.getId() + "/portfolio/photo" : null;

        return new PrivatePortfolioResponse(
                talent.getId(),
                creatorName,
                talent.getTalentName(),
                talent.getCategory(),
                talent.getDescription(),
                talent.getAchievement(),
                talent.getCity(),
                talent.getHeadline(),
                talent.getAbout() != null && !talent.getAbout().isBlank()
                        ? talent.getAbout()
                        : talent.getDescription(),
                talent.getGenres() != null && !talent.getGenres().isBlank()
                        ? talent.getGenres()
                        : talent.getCategory(),
                talent.getLanguages(),
                talent.getVocalStyle() != null && !talent.getVocalStyle().isBlank()
                        ? talent.getVocalStyle()
                        : talent.getTalentName(),
                talent.getExperienceLevel() != null ? talent.getExperienceLevel().name() : null,
                talent.getExperienceSummary(),
                talent.getAvailability() != null
                        ? talent.getAvailability().name()
                        : AvailabilityStatus.AVAILABLE.name(),
                talent.isEffectivePublic(),
                hasPhoto,
                photoUrl,
                talent.getPortfolioUpdatedAt(),
                media
        );
    }

    private PublicPortfolioResponse toPublicResponse(
            Talent talent,
            String creatorName,
            List<PortfolioMediaResponse> media) {
        boolean hasPhoto = talent.getProfilePhotoStorageKey() != null
                && !talent.getProfilePhotoStorageKey().isBlank();
        String photoUrl = hasPhoto ? "/api/talents/" + talent.getId() + "/portfolio/photo" : null;

        return new PublicPortfolioResponse(
                talent.getId(),
                creatorName,
                talent.getTalentName(),
                talent.getCategory(),
                talent.getAchievement(),
                talent.getCity(),
                talent.getHeadline(),
                talent.getAbout() != null && !talent.getAbout().isBlank()
                        ? talent.getAbout()
                        : talent.getDescription(),
                talent.getGenres() != null && !talent.getGenres().isBlank()
                        ? talent.getGenres()
                        : talent.getCategory(),
                talent.getLanguages(),
                talent.getVocalStyle() != null && !talent.getVocalStyle().isBlank()
                        ? talent.getVocalStyle()
                        : talent.getTalentName(),
                talent.getExperienceLevel() != null ? talent.getExperienceLevel().name() : null,
                talent.getExperienceSummary(),
                talent.getAvailability() != null
                        ? talent.getAvailability().name()
                        : AvailabilityStatus.AVAILABLE.name(),
                talent.isEffectivePublic(),
                hasPhoto,
                photoUrl,
                media
        );
    }

    private ExperienceLevel parseExperienceLevel(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ExperienceLevel.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid experience level. Allowed: BEGINNER, EMERGING, PROFESSIONAL"
            );
        }
    }

    private AvailabilityStatus parseAvailability(String value) {
        if (value == null || value.isBlank()) {
            return AvailabilityStatus.AVAILABLE;
        }
        try {
            return AvailabilityStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid availability status. Allowed: AVAILABLE, OPEN_TO_COLLABORATION, CURRENTLY_BOOKED"
            );
        }
    }

    private String extractPrimaryGenre(String genres, String fallbackCategory) {
        if (genres != null && !genres.isBlank()) {
            String first = genres.split(",")[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        return trimOrNull(fallbackCategory);
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    public record UpdatePortfolioCommand(
            String talentName,
            String category,
            String description,
            String city,
            String headline,
            String about,
            String genres,
            String languages,
            String vocalStyle,
            String experienceLevel,
            String experienceSummary,
            String achievement,
            String availability,
            Boolean portfolioPublic
    ) {}

    public record PortfolioMediaResponse(
            Long id,
            Long talentId,
            String mediaType,
            String sourceType,
            String title,
            String description,
            String externalUrl,
            String originalFilename,
            Long fileSize,
            String contentType,
            Integer durationSeconds,
            boolean featured,
            int displayOrder,
            LocalDateTime uploadedAt,
            String streamUrl
    ) {}

    public record PrivatePortfolioResponse(
            Long id,
            String creatorName,
            String talentName,
            String category,
            String description,
            String achievement,
            String city,
            String headline,
            String about,
            String genres,
            String languages,
            String vocalStyle,
            String experienceLevel,
            String experienceSummary,
            String availability,
            boolean portfolioPublic,
            boolean hasPhoto,
            String photoUrl,
            LocalDateTime portfolioUpdatedAt,
            List<PortfolioMediaResponse> media
    ) {}

    public record PublicPortfolioResponse(
            Long id,
            String creatorName,
            String talentName,
            String category,
            String achievement,
            String city,
            String headline,
            String about,
            String genres,
            String languages,
            String vocalStyle,
            String experienceLevel,
            String experienceSummary,
            String availability,
            boolean portfolioPublic,
            boolean hasPhoto,
            String photoUrl,
            List<PortfolioMediaResponse> media
    ) {}

    public record LoadedMediaResource(
            Resource resource,
            String contentType,
            String filename,
            long contentLength
    ) {}

    public record MediaStreamInfo(
            String contentType,
            String filename,
            long contentLength
    ) {}
}
