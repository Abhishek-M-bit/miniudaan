package com.udaan.udaan_backend.service;

import com.udaan.udaan_backend.entity.ApplicationStatus;
import com.udaan.udaan_backend.entity.Opportunity;
import com.udaan.udaan_backend.entity.OpportunityApplication;
import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.OpportunityApplicationRepository;
import com.udaan.udaan_backend.repository.OpportunityRepository;
import com.udaan.udaan_backend.repository.TalentRepository;
import com.udaan.udaan_backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class ApplicationService {

    private static final String DEFAULT_SINGER_NAME = "UDAAN Singer";

    private final OpportunityApplicationRepository applicationRepository;
    private final OpportunityRepository opportunityRepository;
    private final TalentRepository talentRepository;
    private final UserRepository userRepository;

    public ApplicationService(
            OpportunityApplicationRepository applicationRepository,
            OpportunityRepository opportunityRepository,
            TalentRepository talentRepository,
            UserRepository userRepository) {
        this.applicationRepository = applicationRepository;
        this.opportunityRepository = opportunityRepository;
        this.talentRepository = talentRepository;
        this.userRepository = userRepository;
    }

    public SingerApplicationView applyForOpportunity(
            String singerEmail,
            Long opportunityId,
            Long talentId,
            String sampleLink,
            String message) {

        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));

        OpportunityApplication existing = applicationRepository
                .findByOpportunityIdAndSingerEmail(opportunityId, singerEmail)
                .orElse(null);

        if (existing != null && existing.getStatus() != ApplicationStatus.WITHDRAWN) {
            throw new ConflictException("You have already applied to this singing opportunity");
        }

        String validatedSampleLink = validateOptionalHttpUrl(sampleLink);
        String singerName = userRepository.findByEmail(singerEmail)
                .map(User::getFullName)
                .filter(name -> name != null && !name.isBlank())
                .orElse(DEFAULT_SINGER_NAME);

        String singingStyle = null;
        String singingGenre = null;
        if (talentId != null) {
            Talent talent = talentRepository.findById(talentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Singing profile not found"));
            if (!singerEmail.equals(talent.getEmail())) {
                throw new ForbiddenOperationException("You can only attach your own singing profile");
            }
            singingStyle = talent.getTalentName();
            singingGenre = talent.getCategory();
        }

        OpportunityApplication application = existing != null ? existing : new OpportunityApplication();
        LocalDateTime now = LocalDateTime.now();

        application.setOpportunity(opportunity);
        application.setSingerEmail(singerEmail);
        application.setSingerName(singerName);
        application.setTalentId(talentId);
        application.setSingingStyle(singingStyle);
        application.setSingingGenre(singingGenre);
        application.setSampleLink(validatedSampleLink);
        application.setMessage(message != null && !message.isBlank() ? message.trim() : null);
        application.setStatus(ApplicationStatus.PENDING);
        if (application.getAppliedAt() == null || existing != null) {
            application.setAppliedAt(now);
        }
        application.setUpdatedAt(now);

        OpportunityApplication saved = applicationRepository.save(application);
        return toSingerView(saved);
    }

    public List<SingerApplicationView> getSingerApplications(String singerEmail) {
        return applicationRepository.findBySingerEmailOrderByAppliedAtDesc(singerEmail).stream()
                .map(this::toSingerView)
                .toList();
    }

    public SingerApplicationView withdrawApplication(Long applicationId, String singerEmail) {
        OpportunityApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (singerEmail == null || !singerEmail.equals(application.getSingerEmail())) {
            throw new ForbiddenOperationException("You do not have permission to modify this application");
        }

        if (application.getStatus() == ApplicationStatus.ACCEPTED
                || application.getStatus() == ApplicationStatus.REJECTED) {
            throw new IllegalArgumentException("Cannot withdraw a finalized application");
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setUpdatedAt(LocalDateTime.now());
        return toSingerView(applicationRepository.save(application));
    }

    public List<OrganizerApplicationView> getReceivedApplications(String organizerEmail, Long opportunityId) {
        if (opportunityId != null) {
            Opportunity opportunity = opportunityRepository.findById(opportunityId)
                    .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
            if (organizerEmail == null || !organizerEmail.equals(opportunity.getPostedBy())) {
                throw new ForbiddenOperationException("You do not have permission to view applications for this opportunity");
            }
        }

        return applicationRepository.findByOpportunityPostedByOrderByAppliedAtDesc(organizerEmail).stream()
                .filter(app -> opportunityId == null || opportunityId.equals(app.getOpportunity().getId()))
                .map(this::toOrganizerView)
                .toList();
    }

    public OrganizerApplicationView updateApplicationStatus(
            Long applicationId,
            String organizerEmail,
            String requestedStatus) {

        OpportunityApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        Opportunity opportunity = application.getOpportunity();
        if (organizerEmail == null || opportunity == null || !organizerEmail.equals(opportunity.getPostedBy())) {
            throw new ForbiddenOperationException("You do not have permission to review this application");
        }

        if (application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new IllegalArgumentException("Cannot update a withdrawn application");
        }

        ApplicationStatus nextStatus = parseOrganizerStatus(requestedStatus);
        application.setStatus(nextStatus);
        application.setUpdatedAt(LocalDateTime.now());

        return toOrganizerView(applicationRepository.save(application));
    }

    private ApplicationStatus parseOrganizerStatus(String requestedStatus) {
        if (requestedStatus == null || requestedStatus.isBlank()) {
            throw new IllegalArgumentException("Application status is required");
        }
        try {
            ApplicationStatus status = ApplicationStatus.valueOf(requestedStatus.trim().toUpperCase(Locale.ROOT));
            if (status == ApplicationStatus.WITHDRAWN) {
                throw new IllegalArgumentException("Organizers cannot mark an application as WITHDRAWN");
            }
            return status;
        } catch (IllegalArgumentException ex) {
            if (ex.getMessage() != null && ex.getMessage().startsWith("Organizers cannot")) {
                throw ex;
            }
            throw new IllegalArgumentException("Invalid application status. Allowed: PENDING, SHORTLISTED, ACCEPTED, REJECTED");
        }
    }

    private String validateOptionalHttpUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.chars().anyMatch(ch -> Character.isWhitespace(ch) || Character.isISOControl(ch))) {
            throw new IllegalArgumentException("Please provide a valid HTTPS sample link without spaces");
        }
        final URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Please provide a valid sample link starting with https://");
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || !"https".equalsIgnoreCase(scheme) || host == null || host.isBlank()) {
            throw new IllegalArgumentException("Sample link must start with https://");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Sample link must not contain user credentials");
        }
        if (uri.getPort() != -1 && uri.getPort() != 443) {
            throw new IllegalArgumentException("Sample link must use standard HTTPS port");
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if ("localhost".equals(normalizedHost)
                || "127.0.0.1".equals(normalizedHost)
                || "0.0.0.0".equals(normalizedHost)
                || "::1".equals(normalizedHost)
                || "[::1]".equals(normalizedHost)
                || normalizedHost.endsWith(".local")
                || normalizedHost.endsWith(".internal")) {
            throw new IllegalArgumentException("Sample link must point to an external public website");
        }
        return trimmed;
    }

    private SingerApplicationView toSingerView(OpportunityApplication app) {
        Opportunity opp = app.getOpportunity();
        return new SingerApplicationView(
                app.getId(),
                opp.getId(),
                opp.getTitle(),
                opp.getOrganizationName(),
                opp.getCategory(),
                opp.getLocation(),
                opp.getDeadline(),
                app.getTalentId(),
                app.getSingingStyle(),
                app.getSingingGenre(),
                app.getSampleLink(),
                app.getMessage(),
                app.getStatus().name(),
                app.getAppliedAt(),
                app.getUpdatedAt()
        );
    }

    private OrganizerApplicationView toOrganizerView(OpportunityApplication app) {
        Opportunity opp = app.getOpportunity();
        return new OrganizerApplicationView(
                app.getId(),
                opp.getId(),
                opp.getTitle(),
                app.getSingerName(),
                app.getSingerEmail(),
                app.getTalentId(),
                app.getSingingStyle(),
                app.getSingingGenre(),
                app.getSampleLink(),
                app.getMessage(),
                app.getStatus().name(),
                app.getAppliedAt(),
                app.getUpdatedAt()
        );
    }

    public record SingerApplicationView(
            Long id,
            Long opportunityId,
            String opportunityTitle,
            String organizationName,
            String category,
            String location,
            LocalDate deadline,
            Long talentId,
            String singingStyle,
            String singingGenre,
            String sampleLink,
            String message,
            String status,
            LocalDateTime appliedAt,
            LocalDateTime updatedAt
    ) {}

    public record OrganizerApplicationView(
            Long id,
            Long opportunityId,
            String opportunityTitle,
            String singerName,
            String singerEmail,
            Long talentId,
            String singingStyle,
            String singingGenre,
            String sampleLink,
            String message,
            String status,
            LocalDateTime appliedAt,
            LocalDateTime updatedAt
    ) {}
}
