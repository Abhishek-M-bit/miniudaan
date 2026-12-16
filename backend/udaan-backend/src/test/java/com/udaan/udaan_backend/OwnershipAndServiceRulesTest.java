package com.udaan.udaan_backend;

import com.udaan.udaan_backend.entity.ApplicationStatus;
import com.udaan.udaan_backend.entity.MediaSourceType;
import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.entity.Opportunity;
import com.udaan.udaan_backend.entity.OpportunityApplication;
import com.udaan.udaan_backend.entity.PortfolioMedia;
import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.OpportunityApplicationRepository;
import com.udaan.udaan_backend.repository.OpportunityRepository;
import com.udaan.udaan_backend.repository.PortfolioMediaRepository;
import com.udaan.udaan_backend.repository.SavedOpportunityRepository;
import com.udaan.udaan_backend.repository.TalentRepository;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.service.storage.MediaStorageService;
import com.udaan.udaan_backend.service.ApplicationService;
import com.udaan.udaan_backend.service.ConflictException;
import com.udaan.udaan_backend.service.ForbiddenOperationException;
import com.udaan.udaan_backend.service.OpportunityService;
import com.udaan.udaan_backend.service.ResourceNotFoundException;
import com.udaan.udaan_backend.service.TalentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OwnershipAndServiceRulesTest {

    @Mock
    private OpportunityRepository opportunityRepository;

    @Mock
    private OpportunityApplicationRepository applicationRepository;

    @Mock
    private SavedOpportunityRepository savedOpportunityRepository;

    @Mock
    private TalentRepository talentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PortfolioMediaRepository portfolioMediaRepository;

    @Mock
    private MediaStorageService mediaStorageService;

    @InjectMocks
    private OpportunityService opportunityService;

    @InjectMocks
    private TalentService talentService;

    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void organizerCannotEditOrDeleteAnotherOrganizersOpportunity() {
        Opportunity existing = new Opportunity();
        ReflectionTestUtils.setField(existing, "id", 10L);
        existing.setTitle("Original");
        existing.setPostedBy("owner@org.com");

        when(opportunityRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(opportunityRepository.findById(99L)).thenReturn(Optional.empty());

        Opportunity updated = new Opportunity();
        updated.setTitle("Hacked");

        assertThrows(
                ForbiddenOperationException.class,
                () -> opportunityService.updateOpportunity(10L, "other@org.com", updated)
        );
        assertThrows(
                ForbiddenOperationException.class,
                () -> opportunityService.deleteOpportunity(10L, "other@org.com")
        );
        assertThrows(
                ResourceNotFoundException.class,
                () -> opportunityService.deleteOpportunity(99L, "owner@org.com")
        );
    }

    @Test
    void organizerCanDeleteOwnOpportunityAndCascadeDependentRecords() {
        Opportunity existing = new Opportunity();
        ReflectionTestUtils.setField(existing, "id", 10L);
        existing.setPostedBy("owner@org.com");

        when(opportunityRepository.findById(10L)).thenReturn(Optional.of(existing));

        opportunityService.deleteOpportunity(10L, "owner@org.com");

        verify(applicationRepository).deleteByOpportunityId(10L);
        verify(savedOpportunityRepository).deleteByOpportunityId(10L);
        verify(opportunityRepository).delete(existing);
    }

    @Test
    void singerCannotEditOrDeleteAnotherSingersProfile() {
        Talent existing = new Talent();
        ReflectionTestUtils.setField(existing, "id", 5L);
        existing.setEmail("owner@singer.com");

        when(talentRepository.findById(5L)).thenReturn(Optional.of(existing));

        Talent updated = new Talent();
        updated.setTalentName("Pop");

        assertThrows(
                ForbiddenOperationException.class,
                () -> talentService.updateTalent(5L, "other@singer.com", updated)
        );
        assertThrows(
                ForbiddenOperationException.class,
                () -> talentService.deleteTalent(5L, "other@singer.com")
        );
    }

    @Test
    void deleteTalentRemovesMediaMetadataAndDeletesStoredFilesAndPhoto() {
        Talent existing = new Talent();
        ReflectionTestUtils.setField(existing, "id", 5L);
        existing.setEmail("owner@singer.com");
        existing.setProfilePhotoStorageKey("photos/avatar-uuid.jpg");

        PortfolioMedia audio = new PortfolioMedia();
        audio.setTalent(existing);
        audio.setMediaType(MediaType.AUDIO);
        audio.setSourceType(MediaSourceType.UPLOAD);
        audio.setStorageKey("audio/sample-uuid.mp3");

        PortfolioMedia externalVideo = new PortfolioMedia();
        externalVideo.setTalent(existing);
        externalVideo.setMediaType(MediaType.VIDEO);
        externalVideo.setSourceType(MediaSourceType.EXTERNAL_URL);
        externalVideo.setExternalUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ");

        when(talentRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(portfolioMediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(5L))
                .thenReturn(List.of(audio, externalVideo));

        talentService.deleteTalent(5L, "owner@singer.com");

        verify(portfolioMediaRepository).deleteByTalentId(5L);
        verify(talentRepository).delete(existing);
        verify(mediaStorageService).deleteIfExists("audio/sample-uuid.mp3");
        verify(mediaStorageService).deleteIfExists("photos/avatar-uuid.jpg");
    }

    @Test
    void duplicateApplicationIsRejectedAndOrganizerOwnershipEnforcedOnStatusUpdate() {
        Opportunity opp = new Opportunity();
        ReflectionTestUtils.setField(opp, "id", 1L);
        opp.setTitle("Playback Hunt");
        opp.setPostedBy("owner@org.com");

        OpportunityApplication existingApp = new OpportunityApplication();
        ReflectionTestUtils.setField(existingApp, "id", 20L);
        existingApp.setOpportunity(opp);
        existingApp.setSingerEmail("singer@example.com");
        existingApp.setSingerName("Asha");
        existingApp.setStatus(ApplicationStatus.PENDING);

        when(opportunityRepository.findById(1L)).thenReturn(Optional.of(opp));
        when(opportunityApplicationRepositoryMockLookup(1L, "singer@example.com"))
                .thenReturn(Optional.of(existingApp));

        assertThrows(
                ConflictException.class,
                () -> applicationService.applyForOpportunity("singer@example.com", 1L, null, null, "Hello")
        );

        when(applicationRepository.findById(20L)).thenReturn(Optional.of(existingApp));

        assertThrows(
                ForbiddenOperationException.class,
                () -> applicationService.updateApplicationStatus(20L, "other@org.com", "SHORTLISTED")
        );

        when(applicationRepository.save(any(OpportunityApplication.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ApplicationService.OrganizerApplicationView updated =
                applicationService.updateApplicationStatus(20L, "owner@org.com", "SHORTLISTED");
        assertEquals("SHORTLISTED", updated.status());
    }

    @Test
    void sampleLinkValidationEnforcesHttpsAndRejectsUnsafeUrls() {
        Opportunity opp = new Opportunity();
        ReflectionTestUtils.setField(opp, "id", 2L);
        opp.setTitle("Sufi Evening Audition");
        opp.setPostedBy("owner@org.com");

        when(opportunityRepository.findById(2L)).thenReturn(Optional.of(opp));
        when(applicationRepository.findByOpportunityIdAndSingerEmail(2L, "singer@example.com"))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmail("singer@example.com")).thenReturn(Optional.empty());
        when(applicationRepository.save(any(OpportunityApplication.class)))
                .thenAnswer(inv -> {
                    OpportunityApplication app = inv.getArgument(0);
                    ReflectionTestUtils.setField(app, "id", 99L);
                    return app;
                });

        ApplicationService.SingerApplicationView valid = applicationService.applyForOpportunity(
                "singer@example.com", 2L, null, "https://soundcloud.com/singer/raag-yaman", "Trained vocalist"
        );
        assertEquals("https://soundcloud.com/singer/raag-yaman", valid.sampleLink());

        assertThrows(IllegalArgumentException.class, () -> applicationService.applyForOpportunity(
                "singer@example.com", 2L, null, "http://example.com/sample.mp3", "Hello"
        ));
        assertThrows(IllegalArgumentException.class, () -> applicationService.applyForOpportunity(
                "singer@example.com", 2L, null, "javascript:alert(1)", "Hello"
        ));
        assertThrows(IllegalArgumentException.class, () -> applicationService.applyForOpportunity(
                "singer@example.com", 2L, null, "https://user:pass@youtube.com/watch?v=123456", "Hello"
        ));
        assertThrows(IllegalArgumentException.class, () -> applicationService.applyForOpportunity(
                "singer@example.com", 2L, null, "https://localhost:8080/internal", "Hello"
        ));
        assertThrows(IllegalArgumentException.class, () -> applicationService.applyForOpportunity(
                "singer@example.com", 2L, null, "https://127.0.0.1/secret", "Hello"
        ));
    }

    private Optional<OpportunityApplication> opportunityApplicationRepositoryMockLookup(Long oppId, String email) {
        return applicationRepository.findByOpportunityIdAndSingerEmail(oppId, email);
    }
}
