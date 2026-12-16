package com.udaan.udaan_backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.udaan.udaan_backend.repository.PortfolioMediaRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class FullWorkflowIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private PortfolioMediaRepository portfolioMediaRepository;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    @Test
    void completeDualPortalAndSingerPortfolioLifecycleAgainstIsolatedDatabase() throws Exception {
        // 1. Register synthetic Singer and Organizer (reject ADMIN public registration)
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Admin Block\",\"email\":\"admin-e2e@example.com\",\"password\":\"secret123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ananya Verma\",\"email\":\"ananya-e2e@example.com\",\"password\":\"secret123\",\"role\":\"SINGER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("SINGER"));

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Swar Studio\",\"email\":\"swar-e2e@example.com\",\"password\":\"secret123\",\"role\":\"ORGANIZER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ORGANIZER"));

        // Login both synthetic accounts
        String singerToken = loginAndExtractToken("ananya-e2e@example.com", "secret123");
        String organizerToken = loginAndExtractToken("swar-e2e@example.com", "secret123");

        // Verify role boundaries
        mockMvc.perform(post("/api/opportunities")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Blocked",
                                  "description": "Blocked",
                                  "category": "Audition",
                                  "eligibility": "All",
                                  "location": "Delhi",
                                  "deadline": "2027-06-01",
                                  "applicationLink": "https://example.com",
                                  "organizationName": "Blocked"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/talents/my")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());

        // 2. Organizer sets organization profile and publishes opportunity
        mockMvc.perform(put("/api/organization/profile")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "organizationName": "Swar Studio Productions",
                                  "organizationType": "Music Label",
                                  "description": "Independent vocal recording house",
                                  "location": "Mumbai",
                                  "website": "https://swarstudio.example.com",
                                  "contactEmail": "casting@swarstudio.example.com"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(true));

        MvcResult oppResult = mockMvc.perform(post("/api/opportunities")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Monsoon Playback Audition",
                                  "description": "Looking for trained semi-classical and folk voices.",
                                  "category": "Playback",
                                  "eligibility": "Singers aged 18+",
                                  "location": "Mumbai",
                                  "deadline": "2027-08-20",
                                  "applicationLink": "https://swarstudio.example.com/auditions",
                                  "organizationName": "Swar Studio Productions"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long oppId = objectMapper.readTree(oppResult.getResponse().getContentAsString()).get("id").asLong();

        // 3. Singer creates base singing profile and updates full portfolio
        MvcResult talentResult = mockMvc.perform(post("/api/talents")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "talentName": "Semi-Classical & Folk",
                                  "description": "Trained vocalist with live stage experience.",
                                  "category": "Semi-Classical",
                                  "achievement": "All India Youth Gold Medalist"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profilePhotoStorageKey").doesNotExist())
                .andReturn();
        long talentId = objectMapper.readTree(talentResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/talents/" + talentId + "/portfolio")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vocalStyle": "Semi-Classical & Folk Vocalist",
                                  "city": "Pune",
                                  "headline": "Expressive studio and stage singer",
                                  "about": "10 years of vocal riyaz and live concerts.",
                                  "genres": "Semi-Classical, Folk, Bollywood",
                                  "languages": "Hindi, Marathi",
                                  "experienceLevel": "EMERGING",
                                  "experienceSummary": "Performed at 25 festivals",
                                  "achievement": "All India Youth Gold Medalist",
                                  "availability": "AVAILABLE",
                                  "portfolioPublic": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Pune"));

        // 4. Upload photo, audio, video, and YouTube link
        MockMultipartFile photo = new MockMultipartFile(
                "file", "avatar.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0}
        );
        mockMvc.perform(multipart("/api/talents/" + talentId + "/portfolio/photo")
                        .file(photo)
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(true))
                .andExpect(jsonPath("$.profilePhotoStorageKey").doesNotExist());

        MockMultipartFile mp3 = new MockMultipartFile(
                "file", "private_home_take.mp3", "audio/mpeg",
                new byte[]{'I', 'D', '3', 0x04, 0x00, 'A', 'B', 'C', 'D', 'E'}
        );
        MvcResult audioRes = mockMvc.perform(multipart("/api/talents/" + talentId + "/portfolio/media")
                        .file(mp3)
                        .param("mediaType", "AUDIO")
                        .param("title", "Raag Desh Alaap")
                        .param("featured", "true")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isCreated())
                .andReturn();
        long audioId = objectMapper.readTree(audioRes.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile mp4 = new MockMultipartFile(
                "file", "stage_clip.mp4", "video/mp4",
                new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2'}
        );
        MvcResult videoRes = mockMvc.perform(multipart("/api/talents/" + talentId + "/portfolio/media")
                        .file(mp4)
                        .param("mediaType", "VIDEO")
                        .param("title", "Stage Recital Clip")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isCreated())
                .andReturn();
        long videoId = objectMapper.readTree(videoRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/talents/" + talentId + "/portfolio/media/" + videoId)
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Stage Recital (Edited)\",\"description\":\"Full auditorium vocal clip\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Stage Recital (Edited)"));

        MvcResult extRes = mockMvc.perform(post("/api/talents/" + talentId + "/portfolio/media/external")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "YouTube Acoustic Cover",
                                  "description": "Studio session link",
                                  "externalUrl": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                                  "featured": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long extId = objectMapper.readTree(extRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/talents/" + talentId + "/portfolio/media/reorder")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mediaIds\":[" + extId + "," + videoId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        // 5. Public visitor views portfolio, streams Range 206 & 416, and checks privacy hygiene
        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creatorName").value("Ananya Verma"))
                .andExpect(jsonPath("$.portfolioPublic").value(true))
                .andExpect(jsonPath("$.media", hasSize(3)))
                .andExpect(jsonPath("$.media[?(@.id == " + audioId + ")].originalFilename").value(hasItem((Object) null)));

        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/media/" + audioId + "/stream")
                        .header(HttpHeaders.RANGE, "bytes=5-8"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 5-8/10"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().string("ABCD"));

        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/media/" + audioId + "/stream")
                        .header(HttpHeaders.RANGE, "bytes=500-600"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // 6. Toggle Private -> blocked to anonymous/organizer & hidden from discovery, allowed to owner
        mockMvc.perform(put("/api/talents/" + talentId + "/portfolio/visibility")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portfolioPublic\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portfolioPublic").value(false));

        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/public"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/photo"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/media/" + audioId + "/stream"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/talents")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + talentId + ")]").isEmpty());

        mockMvc.perform(get("/api/talents/" + talentId + "/portfolio/public")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portfolioPublic").value(false));

        // Restore Public -> visible in discovery with batched counts
        mockMvc.perform(put("/api/talents/" + talentId + "/portfolio/visibility")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portfolioPublic\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/talents")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + talentId + ")].audioCount", hasItem(1)))
                .andExpect(jsonPath("$[?(@.id == " + talentId + ")].videoCount", hasItem(2)));

        // 7. Singer saves & applies with profile + HTTPS sample link; Organizer reviews & shortlists
        mockMvc.perform(post("/api/saved-opportunities/" + oppId)
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isCreated());

        MvcResult appResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + singerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opportunityId\":" + oppId + ",\"talentId\":" + talentId
                                + ",\"sampleLink\":\"https://soundcloud.com/ananya/raag-desh\",\"message\":\"Would love to audition!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.talentId").value(talentId))
                .andReturn();
        long appId = objectMapper.readTree(appResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/applications/received")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].talentId").value(talentId))
                .andExpect(jsonPath("$[0].singerName").value("Ananya Verma"));

        mockMvc.perform(put("/api/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        // 8. Singer deletes profile -> verifies portfolio_media DB rows & test-upload files removed
        assertFalse(portfolioMediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId).isEmpty());
        mockMvc.perform(delete("/api/talents/" + talentId)
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isNoContent());

        assertEquals(0, portfolioMediaRepository.findByTalentIdOrderByFeaturedDescDisplayOrderAscUploadedAtDesc(talentId).size());
        Path testUploadRoot = Paths.get("target/test-uploads");
        if (Files.exists(testUploadRoot)) {
            try (Stream<Path> walk = Files.walk(testUploadRoot)) {
                List<Path> leftoverFiles = walk.filter(Files::isRegularFile).toList();
                assertTrue(leftoverFiles.isEmpty(), "All uploaded media/photo files should be deleted on profile deletion");
            }
        }
    }

    private String loginAndExtractToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
