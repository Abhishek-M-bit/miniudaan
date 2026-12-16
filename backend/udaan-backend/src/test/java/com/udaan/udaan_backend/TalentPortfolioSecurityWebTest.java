package com.udaan.udaan_backend;

import com.udaan.udaan_backend.controller.GlobalExceptionHandler;
import com.udaan.udaan_backend.controller.TalentController;
import com.udaan.udaan_backend.controller.TalentPortfolioController;
import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.security.JwtAuthenticationFilter;
import com.udaan.udaan_backend.security.JwtService;
import com.udaan.udaan_backend.security.SecurityConfig;
import com.udaan.udaan_backend.service.ForbiddenOperationException;
import com.udaan.udaan_backend.service.TalentPortfolioService;
import com.udaan.udaan_backend.service.storage.MediaStorageException;
import com.udaan.udaan_backend.service.TalentPortfolioService.LoadedMediaResource;
import com.udaan.udaan_backend.service.TalentPortfolioService.PortfolioMediaResponse;
import com.udaan.udaan_backend.service.TalentPortfolioService.PublicPortfolioResponse;
import com.udaan.udaan_backend.service.TalentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        TalentController.class,
        TalentPortfolioController.class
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
class TalentPortfolioSecurityWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TalentService talentService;

    @MockitoBean
    private TalentPortfolioService portfolioService;

    @Test
    void publicVisitorCanViewPublicPortfolioWithoutLogin() throws Exception {
        PortfolioMediaResponse safeMedia = new PortfolioMediaResponse(
                10L, 1L, "AUDIO", "UPLOAD", "Raag Yaman", "Live clip", null,
                null, 8L, "audio/mpeg", 120, true, 0, LocalDateTime.now(),
                "/api/talents/1/portfolio/media/10/stream"
        );
        PublicPortfolioResponse response = new PublicPortfolioResponse(
                1L,
                "Meera Nair",
                "Hindustani Classical",
                "Classical",
                "National Youth Winner",
                "Mumbai",
                "Classical & Playback Singer",
                "Trained vocalist.",
                "Classical, Playback",
                "Hindi, Marathi",
                "Hindustani Classical",
                "EMERGING",
                "15 stage concerts",
                "AVAILABLE",
                true,
                false,
                null,
                List.of(safeMedia)
        );
        when(portfolioService.getPublicPortfolio(1L, null)).thenReturn(response);

        mockMvc.perform(get("/api/talents/1/portfolio/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creatorName").value("Meera Nair"))
                .andExpect(jsonPath("$.city").value("Mumbai"))
                .andExpect(jsonPath("$.portfolioPublic").value(true))
                .andExpect(jsonPath("$.media[0].originalFilename").doesNotExist());
    }

    @Test
    void privatePortfolioPhotoAndMediaReturnForbiddenToVisitorsAndOtherUsers() throws Exception {
        String otherSingerToken = jwtService.generateToken("other@example.com", "SINGER");

        when(portfolioService.getPublicPortfolio(2L, null))
                .thenThrow(new ForbiddenOperationException("This singer portfolio is private"));
        when(portfolioService.loadMediaStream(2L, 10L, null))
                .thenThrow(new ForbiddenOperationException("This singer portfolio is private"));
        when(portfolioService.loadProfilePhoto(2L, null))
                .thenThrow(new ForbiddenOperationException("This singer portfolio is private"));
        when(portfolioService.loadProfilePhoto(2L, "other@example.com"))
                .thenThrow(new ForbiddenOperationException("This singer portfolio is private"));

        mockMvc.perform(get("/api/talents/2/portfolio/public"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/talents/2/portfolio/media/10/stream"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/talents/2/portfolio/photo"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/talents/2/portfolio/photo")
                        .header("Authorization", "Bearer " + otherSingerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedOwnerCanPreviewOwnPrivatePortfolioPhotoAndMediaStream() throws Exception {
        String ownerToken = jwtService.generateToken("hidden@example.com", "SINGER");
        PublicPortfolioResponse privatePreview = new PublicPortfolioResponse(
                2L, "Hidden Singer", "Ghazal", "Ghazal", null, "Delhi",
                null, "Private bio.", "Ghazal", "Hindi, Urdu", "Ghazal",
                "EMERGING", null, "AVAILABLE", false, true,
                "/api/talents/2/portfolio/photo", List.of()
        );
        when(portfolioService.getPublicPortfolio(2L, "hidden@example.com")).thenReturn(privatePreview);
        when(portfolioService.loadProfilePhoto(2L, "hidden@example.com")).thenReturn(
                new LoadedMediaResource(new ByteArrayResource(new byte[]{(byte) 0x89, 'P', 'N', 'G'}), "image/png", "photo.png", 4L)
        );
        when(portfolioService.loadMediaStream(2L, 10L, "hidden@example.com")).thenReturn(
                new LoadedMediaResource(new ByteArrayResource("ABCDEFGHIJ".getBytes(StandardCharsets.US_ASCII)), "audio/mpeg", "track.mp3", 10L)
        );

        mockMvc.perform(get("/api/talents/2/portfolio/public")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portfolioPublic").value(false));

        mockMvc.perform(get("/api/talents/2/portfolio/photo")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(get("/api/talents/2/portfolio/media/10/stream")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void streamingSupportsHttpRangesNosniffAndReturns416OnInvalidRanges() throws Exception {
        byte[] payload = "0123456789".getBytes(StandardCharsets.US_ASCII);
        when(portfolioService.loadMediaStream(1L, 10L, null)).thenReturn(
                new LoadedMediaResource(new ByteArrayResource(payload), "audio/mpeg", "sample.mp3", payload.length)
        );

        mockMvc.perform(get("/api/talents/1/portfolio/media/10/stream")
                        .header(HttpHeaders.RANGE, "bytes=0-3"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 0-3/10"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().string("0123"));

        mockMvc.perform(get("/api/talents/1/portfolio/media/10/stream")
                        .header(HttpHeaders.RANGE, "bytes=99999-"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes */10"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(get("/api/talents/1/portfolio/media/10/stream")
                        .header(HttpHeaders.RANGE, "bytes=invalid"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void anotherSingerCannotUpdateUploadOrDeleteAnotherSingersMediaAndCorsAllowsRange() throws Exception {
        String otherSingerToken = jwtService.generateToken("attacker@example.com", "SINGER");
        MockMultipartFile mp3 = new MockMultipartFile(
                "file", "song.mp3", "audio/mpeg", new byte[]{'I', 'D', '3', 4, 0, 0, 0, 0}
        );

        when(portfolioService.uploadMedia(
                eq(1L), eq("attacker@example.com"), any(), eq(MediaType.AUDIO), anyString(), any(), eq(false), any()
        )).thenThrow(new ForbiddenOperationException("You do not have permission to access this portfolio"));
        when(portfolioService.updateMedia(
                eq(1L), eq(10L), eq("attacker@example.com"), anyString(), any(), any(), any()
        )).thenThrow(new ForbiddenOperationException("You do not have permission to access this portfolio"));
        doThrow(new ForbiddenOperationException("You do not have permission to access this portfolio"))
                .when(portfolioService).deleteMedia(1L, 10L, "attacker@example.com");

        mockMvc.perform(multipart("/api/talents/1/portfolio/media")
                        .file(mp3)
                        .param("mediaType", "AUDIO")
                        .param("title", "Unauthorized")
                        .header("Authorization", "Bearer " + otherSingerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/talents/1/portfolio/media/10")
                        .header("Authorization", "Bearer " + otherSingerToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hijacked\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/talents/1/portfolio/media/10")
                        .header("Authorization", "Bearer " + otherSingerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(options("/api/talents/1/portfolio/media/10/stream")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Range, Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Headers", containsString("Range")));
    }

    @Test
    void storageProviderFailureReturnsServiceUnavailableWithoutLeakingInternalDetails() throws Exception {
        when(portfolioService.loadMediaStream(1L, 10L, null))
                .thenThrow(new MediaStorageException("Bucket https://secret-internal.r2 failed"));

        mockMvc.perform(get("/api/talents/1/portfolio/media/10/stream"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Media storage service is temporarily unavailable."));
    }

    @Test
    void organizerCannotEditOrUploadSingerPortfolioMedia() throws Exception {
        String organizerToken = jwtService.generateToken("org@example.com", "ORGANIZER");
        MockMultipartFile mp3 = new MockMultipartFile(
                "file", "song.mp3", "audio/mpeg", new byte[]{'I', 'D', '3', 4, 0, 0, 0, 0}
        );

        mockMvc.perform(put("/api/talents/1/portfolio")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Mumbai\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/talents/1/portfolio/media")
                        .file(mp3)
                        .param("mediaType", MediaType.AUDIO.name())
                        .param("title", "Sample")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/talents/1/portfolio/media/10")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void singerReceivesBadRequestForInvalidMediaUpload() throws Exception {
        String singerToken = jwtService.generateToken("meera@example.com", "SINGER");
        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", new byte[]{'M', 'Z'}
        );

        when(portfolioService.uploadMedia(
                eq(1L),
                eq("meera@example.com"),
                any(),
                eq(MediaType.AUDIO),
                anyString(),
                any(),
                eq(false),
                any()
        )).thenThrow(new IllegalArgumentException("Executable or script files are not allowed"));

        mockMvc.perform(multipart("/api/talents/1/portfolio/media")
                        .file(badFile)
                        .param("mediaType", "AUDIO")
                        .param("title", "Bad file")
                        .header("Authorization", "Bearer " + singerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Executable or script files are not allowed"));
    }
}
