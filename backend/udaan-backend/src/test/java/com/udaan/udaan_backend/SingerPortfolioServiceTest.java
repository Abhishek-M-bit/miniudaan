package com.udaan.udaan_backend;

import com.udaan.udaan_backend.entity.MediaSourceType;
import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.entity.PortfolioMedia;
import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.TalentDiscoveryResponse;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.PortfolioMediaRepository;
import com.udaan.udaan_backend.repository.TalentRepository;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.service.ForbiddenOperationException;
import com.udaan.udaan_backend.service.TalentPortfolioService;
import com.udaan.udaan_backend.service.TalentPortfolioService.PrivatePortfolioResponse;
import com.udaan.udaan_backend.service.TalentPortfolioService.PublicPortfolioResponse;
import com.udaan.udaan_backend.service.TalentPortfolioService.UpdatePortfolioCommand;
import com.udaan.udaan_backend.service.TalentService;
import com.udaan.udaan_backend.service.storage.MediaStorageService;
import com.udaan.udaan_backend.service.storage.MediaValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class SingerPortfolioServiceTest {

    @Mock
    private TalentRepository talentRepository;

    @Mock
    private PortfolioMediaRepository mediaRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MediaStorageService storageService;

    private MediaValidationService validationService;
    private TalentPortfolioService portfolioService;
    private TalentService talentService;

    @BeforeEach
    void setUp() {
        validationService = new MediaValidationService(20L * 1024 * 1024, 100L * 1024 * 1024, 5L * 1024 * 1024);
        portfolioService = new TalentPortfolioService(
                talentRepository,
                mediaRepository,
                userRepository,
                storageService,
                validationService
        );
        talentService = new TalentService(talentRepository, userRepository, mediaRepository, storageService);
    }

    private Talent sampleTalent(Long id, String email, boolean isPublic) {
        Talent t = new Talent();
        ReflectionTestUtils.setField(t, "id", id);
        t.setEmail(email);
        t.setTalentName("Hindustani Classical");
        t.setCategory("Classical");
        t.setDescription("Trained classical singer.");
        t.setPortfolioPublic(isPublic);
        return t;
    }

    @Test
    void singerCanUpdateOwnPortfolioAndCannotUpdateAnotherSingersPortfolio() {
        Talent own = sampleTalent(1L, "meera@example.com", true);
        User meera = new User();
        meera.setEmail("meera@example.com");
        meera.setFullName("Meera Nair");

        when(talentRepository.findById(1L)).thenReturn(Optional.of(own));
        when(talentRepository.save(any(Talent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findByEmail("meera@example.com")).thenReturn(Optional.of(meera));
        when(mediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(1L))
                .thenReturn(List.of());

        UpdatePortfolioCommand cmd = new UpdatePortfolioCommand(
                null, null, null,
                "Mumbai",
                "Classical & Playback Singer",
                "Trained for 8 years in Khayal.",
                "Classical, Playback",
                "Hindi, Marathi",
                "Hindustani Classical",
                "EMERGING",
                "Performed in 15 live concerts.",
                "State Winner",
                "AVAILABLE",
                true
        );

        PrivatePortfolioResponse updated = portfolioService.updatePortfolio(1L, "meera@example.com", cmd);
        assertEquals("Mumbai", updated.city());
        assertEquals("EMERGING", updated.experienceLevel());
        assertEquals("Hindi, Marathi", updated.languages());

        assertThrows(
                ForbiddenOperationException.class,
                () -> portfolioService.updatePortfolio(1L, "other@example.com", cmd)
        );
    }

    @Test
    void publicVisitorsCanViewPublicPortfolioButPrivatePortfoliosAndMediaAreProtected() {
        Talent publicTalent = sampleTalent(1L, "meera@example.com", true);
        Talent privateTalent = sampleTalent(2L, "hidden@example.com", false);
        privateTalent.setProfilePhotoStorageKey("photos/hidden.png");
        privateTalent.setProfilePhotoContentType("image/png");
        privateTalent.setProfilePhotoFilename("secret-local-photo.png");

        PortfolioMedia publicMedia = new PortfolioMedia();
        ReflectionTestUtils.setField(publicMedia, "id", 11L);
        publicMedia.setTalent(publicTalent);
        publicMedia.setOwnerEmail("meera@example.com");
        publicMedia.setMediaType(MediaType.AUDIO);
        publicMedia.setSourceType(MediaSourceType.UPLOAD);
        publicMedia.setTitle("Raag Yaman Live");
        publicMedia.setOriginalFilename("meera_private_home_demo_take4.mp3");

        PortfolioMedia privateMedia = new PortfolioMedia();
        ReflectionTestUtils.setField(privateMedia, "id", 99L);
        privateMedia.setTalent(privateTalent);
        privateMedia.setOwnerEmail("hidden@example.com");
        privateMedia.setMediaType(MediaType.AUDIO);
        privateMedia.setSourceType(MediaSourceType.UPLOAD);
        privateMedia.setTitle("Studio Audition");
        privateMedia.setOriginalFilename("hidden_take1.mp3");
        privateMedia.setStorageKey("audio/hidden.mp3");
        privateMedia.setContentType("audio/mpeg");

        when(talentRepository.findById(1L)).thenReturn(Optional.of(publicTalent));
        when(talentRepository.findById(2L)).thenReturn(Optional.of(privateTalent));
        when(mediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(1L))
                .thenReturn(List.of(publicMedia));
        when(mediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(2L))
                .thenReturn(List.of(privateMedia));
        when(mediaRepository.findByIdAndTalentId(99L, 2L)).thenReturn(Optional.of(privateMedia));
        when(storageService.loadAsResource("photos/hidden.png")).thenReturn(new ByteArrayResource(new byte[]{1, 2}));
        when(storageService.loadAsResource("audio/hidden.mp3")).thenReturn(new ByteArrayResource(new byte[]{3, 4}));

        PublicPortfolioResponse pub = portfolioService.getPublicPortfolio(1L, null);
        assertEquals(1L, pub.id());
        assertTrue(pub.portfolioPublic());
        assertEquals("Raag Yaman Live", pub.media().get(0).title());
        assertNull(pub.media().get(0).originalFilename());

        // Anonymous visitor and other users blocked from private portfolio and its media/photo
        assertThrows(ForbiddenOperationException.class, () -> portfolioService.getPublicPortfolio(2L, null));
        assertThrows(ForbiddenOperationException.class, () -> portfolioService.getPublicPortfolio(2L, "other@example.com"));
        assertThrows(ForbiddenOperationException.class, () -> portfolioService.loadMediaStream(2L, 99L, "other@example.com"));
        assertThrows(ForbiddenOperationException.class, () -> portfolioService.loadProfilePhoto(2L, null));
        assertThrows(ForbiddenOperationException.class, () -> portfolioService.loadProfilePhoto(2L, "other@example.com"));

        // Owner can preview their own private portfolio, photo, and media stream
        PublicPortfolioResponse ownerPreview = portfolioService.getPublicPortfolio(2L, "hidden@example.com");
        assertEquals(2L, ownerPreview.id());
        assertFalse(ownerPreview.portfolioPublic());
        assertNotNull(portfolioService.loadProfilePhoto(2L, "hidden@example.com"));
        assertNotNull(portfolioService.loadMediaStream(2L, 99L, "hidden@example.com"));
    }

    @Test
    void uploadMediaIsTransactionalAndNonOwnersCannotMutateOtherSingersMedia() throws NoSuchMethodException {
        Talent own = sampleTalent(1L, "meera@example.com", true);
        PortfolioMedia media = new PortfolioMedia();
        ReflectionTestUtils.setField(media, "id", 55L);
        media.setTalent(own);
        media.setOwnerEmail("meera@example.com");
        media.setMediaType(MediaType.AUDIO);
        media.setSourceType(MediaSourceType.UPLOAD);
        media.setTitle("Existing Track");

        when(talentRepository.findById(1L)).thenReturn(Optional.of(own));

        MockMultipartFile mp3 = new MockMultipartFile(
                "file", "song.mp3", "audio/mpeg", new byte[]{'I', 'D', '3', 4, 0, 0, 0, 0}
        );

        assertThrows(
                ForbiddenOperationException.class,
                () -> portfolioService.uploadMedia(1L, "attacker@example.com", mp3, MediaType.AUDIO, "Hijack", null, false, null)
        );
        assertThrows(
                ForbiddenOperationException.class,
                () -> portfolioService.updateMedia(1L, 55L, "attacker@example.com", "Hacked", null, true, 0)
        );
        assertThrows(
                ForbiddenOperationException.class,
                () -> portfolioService.deleteMedia(1L, 55L, "attacker@example.com")
        );

        Method uploadMethod = TalentPortfolioService.class.getMethod(
                "uploadMedia",
                Long.class, String.class, org.springframework.web.multipart.MultipartFile.class,
                MediaType.class, String.class, String.class, boolean.class, Integer.class
        );
        assertTrue(uploadMethod.isAnnotationPresent(Transactional.class));

        PortfolioMedia previouslyFeatured = new PortfolioMedia();
        ReflectionTestUtils.setField(previouslyFeatured, "id", 10L);
        previouslyFeatured.setTalent(own);
        previouslyFeatured.setMediaType(MediaType.AUDIO);
        previouslyFeatured.setFeatured(true);

        when(storageService.store(any(), anyString(), anyString())).thenReturn("audio/temp-featured.mp3");
        when(mediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(1L))
                .thenReturn(List.of(previouslyFeatured));
        when(mediaRepository.save(any(PortfolioMedia.class)))
                .thenThrow(new RuntimeException("Simulated persistence failure"));

        assertThrows(
                RuntimeException.class,
                () -> portfolioService.uploadMedia(1L, "meera@example.com", mp3, MediaType.AUDIO, "New Featured", null, true, null)
        );
        verify(storageService).deleteIfExists("audio/temp-featured.mp3");
    }

    @Test
    void mediaDeletionChecksOwnershipAndFailedUploadCleansUpStoredFile() {
        Talent own = sampleTalent(1L, "meera@example.com", true);
        PortfolioMedia media = new PortfolioMedia();
        ReflectionTestUtils.setField(media, "id", 55L);
        media.setTalent(own);
        media.setOwnerEmail("meera@example.com");
        media.setMediaType(MediaType.AUDIO);
        media.setSourceType(MediaSourceType.UPLOAD);
        media.setStorageKey("audio/uuid-file.mp3");

        when(talentRepository.findById(1L)).thenReturn(Optional.of(own));
        when(mediaRepository.findByIdAndTalentId(55L, 1L)).thenReturn(Optional.of(media));

        // Non-owner cannot delete media and storage is untouched
        assertThrows(
                ForbiddenOperationException.class,
                () -> portfolioService.deleteMedia(1L, 55L, "attacker@example.com")
        );
        verify(storageService, never()).deleteIfExists(anyString());

        // Owner can delete media and storage object is cleaned up
        portfolioService.deleteMedia(1L, 55L, "meera@example.com");
        verify(mediaRepository).delete(media);
        verify(storageService).deleteIfExists("audio/uuid-file.mp3");

        // Orphan file cleanup on DB save failure
        byte[] mp3Header = new byte[]{'I', 'D', '3', 0x04, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile mp3 = new MockMultipartFile("file", "track.mp3", "audio/mpeg", mp3Header);
        when(storageService.store(any(), anyString(), anyString())).thenReturn("audio/temp-uuid.mp3");
        when(mediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(1L))
                .thenReturn(List.of());
        when(mediaRepository.save(any(PortfolioMedia.class)))
                .thenThrow(new RuntimeException("Simulated DB failure"));

        assertThrows(
                RuntimeException.class,
                () -> portfolioService.uploadMedia(1L, "meera@example.com", mp3, MediaType.AUDIO, "Track", null, false, null)
        );
        verify(storageService).deleteIfExists("audio/temp-uuid.mp3");
    }

    @Test
    void discoveryExcludesPrivatePortfolios() {
        Talent pub = sampleTalent(1L, "pub@example.com", true);
        Talent priv = sampleTalent(2L, "priv@example.com", false);

        User uPub = new User();
        uPub.setEmail("pub@example.com");
        uPub.setFullName("Public Singer");

        when(talentRepository.findAllEffectivePublic()).thenReturn(List.of(pub, priv));
        when(userRepository.findByEmailIn(anyCollection())).thenReturn(List.of(uPub));
        when(mediaRepository.countByTalentIdsGroupedByType(List.of(1L))).thenReturn(List.of());

        List<TalentDiscoveryResponse> results = talentService.getAllTalentsForDiscovery();
        assertEquals(1, results.size());
        assertEquals("Public Singer", results.get(0).creatorName());
        verify(talentRepository).findAllEffectivePublic();
        verify(talentRepository, never()).findAll();
    }
}
