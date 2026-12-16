package com.udaan.udaan_backend;

import com.udaan.udaan_backend.controller.ApplicationController;
import com.udaan.udaan_backend.controller.GlobalExceptionHandler;
import com.udaan.udaan_backend.controller.OpportunityController;
import com.udaan.udaan_backend.controller.OrganizationProfileController;
import com.udaan.udaan_backend.controller.SavedOpportunityController;
import com.udaan.udaan_backend.controller.TalentController;
import com.udaan.udaan_backend.entity.Opportunity;
import com.udaan.udaan_backend.entity.Talent;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.security.JwtAuthenticationFilter;
import com.udaan.udaan_backend.security.JwtService;
import com.udaan.udaan_backend.security.SecurityConfig;
import com.udaan.udaan_backend.service.ApplicationService;
import com.udaan.udaan_backend.service.OpportunityService;
import com.udaan.udaan_backend.service.OrganizationProfileService;
import com.udaan.udaan_backend.service.SavedOpportunityService;
import com.udaan.udaan_backend.service.TalentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        TalentController.class,
        OpportunityController.class,
        OrganizationProfileController.class,
        ApplicationController.class,
        SavedOpportunityController.class
})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "udaan.jwt.secret=dWRhYW4tdGVzdC1qd3Qtc2VjcmV0LWtleS0xMjM0NTY3ODkwMTI=",
        "udaan.jwt.expiration=86400000"
})
class RoleAuthorizationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TalentService talentService;

    @MockitoBean
    private OpportunityService opportunityService;

    @MockitoBean
    private OrganizationProfileService organizationProfileService;

    @MockitoBean
    private ApplicationService applicationService;

    @MockitoBean
    private SavedOpportunityService savedOpportunityService;

    private String opportunityPayload() {
        return """
                {
                  "title": "Classical Vocal Audition",
                  "description": "National audition for classical singers",
                  "category": "Audition",
                  "eligibility": "Singers aged 18-30",
                  "location": "Mumbai",
                  "deadline": "2027-01-15",
                  "applicationLink": "https://example.com/apply",
                  "organizationName": "Sangeet Sabha"
                }
                """;
    }

    private String talentPayload() {
        return """
                {
                  "talentName": "Hindustani Classical",
                  "description": "Trained in Khayal and Thumri vocals",
                  "category": "Classical",
                  "achievement": "State youth festival winner"
                }
                """;
    }

    @Test
    void singerCannotPostOrManageOrganizerOpportunities() throws Exception {
        String singerToken = jwtService.generateToken("singer@example.com", "SINGER");

        mockMvc.perform(post("/api/opportunities")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(opportunityPayload()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/opportunities/my")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/opportunities/1")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(opportunityPayload()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/opportunities/1")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/applications/received")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/organization/profile")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerCannotAccessSingerOnlyActions() throws Exception {
        String organizerToken = jwtService.generateToken("org@example.com", "ORGANIZER");

        mockMvc.perform(post("/api/talents")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(talentPayload()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/talents/my")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opportunityId\": 1, \"message\": \"I would love to audition\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/applications/my")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/applications/1/withdraw")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/saved-opportunities/1")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerCanPostOpportunitiesAndDiscoverSingers() throws Exception {
        String organizerToken = jwtService.generateToken("org@example.com", "ORGANIZER");

        when(opportunityService.createOpportunity(any(Opportunity.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(talentService.getAllTalentsForDiscovery()).thenReturn(List.of());

        mockMvc.perform(post("/api/opportunities")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(opportunityPayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/talents")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk());
    }

    @Test
    void singerCanCreateSingingProfileBrowseOpportunitiesAndApply() throws Exception {
        String singerToken = jwtService.generateToken("singer@example.com", "SINGER");

        when(talentService.createTalent(any(Talent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(opportunityService.getAllOpportunities()).thenReturn(List.of());
        when(applicationService.applyForOpportunity(anyString(), anyLong(), any(), any(), anyString()))
                .thenReturn(new ApplicationService.SingerApplicationView(
                        10L, 1L, "Classical Vocal Audition", "Sangeet Sabha",
                        "Audition", "Mumbai", null, null, "Hindustani Classical", "Classical",
                        null, "Excited to audition", "PENDING", LocalDateTime.now(), LocalDateTime.now()
                ));

        mockMvc.perform(post("/api/talents")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(talentPayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/opportunities")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opportunityId\": 1, \"message\": \"Excited to audition\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void corsPreflightSucceedsWithoutJwtAndProtectedEndpointsRequireAuth() throws Exception {
        mockMvc.perform(options("/api/opportunities")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(get("/api/opportunities"))
                .andExpect(status().isUnauthorized());
    }
}
