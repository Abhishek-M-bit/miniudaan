package com.udaan.udaan_backend;

import com.udaan.udaan_backend.controller.ApplicationController;
import com.udaan.udaan_backend.controller.GlobalExceptionHandler;
import com.udaan.udaan_backend.controller.HealthController;
import com.udaan.udaan_backend.controller.OpportunityController;
import com.udaan.udaan_backend.controller.OrganizationProfileController;
import com.udaan.udaan_backend.controller.SavedOpportunityController;
import com.udaan.udaan_backend.controller.UserController;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.security.JwtAuthenticationFilter;
import com.udaan.udaan_backend.security.JwtService;
import com.udaan.udaan_backend.security.SecurityConfig;
import com.udaan.udaan_backend.service.ApplicationService;
import com.udaan.udaan_backend.service.EmailAlreadyRegisteredException;
import com.udaan.udaan_backend.service.OpportunityService;
import com.udaan.udaan_backend.service.OrganizationProfileService;
import com.udaan.udaan_backend.service.SavedOpportunityService;
import com.udaan.udaan_backend.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        HealthController.class,
        UserController.class,
        OpportunityController.class,
        ApplicationController.class,
        SavedOpportunityController.class,
        OrganizationProfileController.class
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
class Phase2SecurityAndApiWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private OpportunityService opportunityService;

    @MockitoBean
    private ApplicationService applicationService;

    @MockitoBean
    private SavedOpportunityService savedOpportunityService;

    @MockitoBean
    private OrganizationProfileService organizationProfileService;

    @Test
    void healthDbAndReadyEndpointsDoNotExposeDatabaseNameOrSecrets() throws Exception {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        mockMvc.perform(get("/api/health/db"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Connected"))
                .andExpect(jsonPath("$.database").doesNotExist());

        mockMvc.perform(get("/api/health/ready"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.database").value("Connected"))
                .andExpect(jsonPath("$.storageProvider").value("local"));

        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new RuntimeException("Connection timed out"));

        mockMvc.perform(get("/api/health/ready"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("NOT_READY"))
                .andExpect(jsonPath("$.database").value("Unavailable"));
    }

    @Test
    void userControllerErrorsUseGlobalExceptionHandlerJsonFormat() throws Exception {
        when(userService.registerUser(any()))
                .thenThrow(new EmailAlreadyRegisteredException("Email is already registered!"));
        when(userService.loginUser(anyString(), anyString()))
                .thenThrow(new IllegalArgumentException("Invalid email or password"));

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Singer\",\"email\":\"dup@example.com\",\"password\":\"secret123\",\"role\":\"SINGER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Email is already registered!"))
                .andExpect(jsonPath("$.timestamp").exists());

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"singer@example.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void corsAllowsLocalhost5173AndRejectsUnauthorizedOriginsAcrossControllers() throws Exception {
        for (String endpoint : new String[]{
                "/api/users/login",
                "/api/opportunities",
                "/api/applications",
                "/api/saved-opportunities/1",
                "/api/organization/profile"
        }) {
            mockMvc.perform(options(endpoint)
                            .header("Origin", "http://localhost:5173")
                            .header("Access-Control-Request-Method", "POST")
                            .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

            mockMvc.perform(options(endpoint)
                            .header("Origin", "http://evil.example.com")
                            .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void corsAllowsMiniudaanVercelAndLocalhost5173ForRegisterAndLoginAndRejectsUnknownOrigins() throws Exception {
        User savedSinger = new User();
        savedSinger.setFullName("Ananya Verma");
        savedSinger.setEmail("ananya@example.com");
        savedSinger.setRole("SINGER");
        when(userService.registerUser(any())).thenReturn(savedSinger);

        for (String origin : List.of("https://miniudaan.vercel.app", "http://localhost:5173")) {
            for (String authEndpoint : List.of("/api/users/register", "/api/users/login")) {
                mockMvc.perform(options(authEndpoint)
                                .header("Origin", origin)
                                .header("Access-Control-Request-Method", "POST")
                                .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                        .andExpect(status().isOk())
                        .andExpect(header().string("Access-Control-Allow-Origin", origin));
            }
        }

        mockMvc.perform(post("/api/users/register")
                        .header("Origin", "https://miniudaan.vercel.app")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ananya Verma\",\"email\":\"ananya@example.com\",\"password\":\"secret123\",\"role\":\"SINGER\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://miniudaan.vercel.app"))
                .andExpect(jsonPath("$.role").value("SINGER"));

        for (String authEndpoint : List.of("/api/users/register", "/api/users/login")) {
            mockMvc.perform(options(authEndpoint)
                            .header("Origin", "https://unknown-site.example.com")
                            .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }

        mockMvc.perform(post("/api/users/register")
                        .header("Origin", "https://unknown-site.example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ananya Verma\",\"email\":\"ananya@example.com\",\"password\":\"secret123\",\"role\":\"SINGER\"}"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void securityConfigNormalizesCorsOriginsByTrimmingWhitespaceAndTrailingSlashes() {
        SecurityConfig customConfig = new SecurityConfig(
                null,
                "  https://miniudaan.vercel.app/ , http://localhost:5173/// , * ,  "
        );

        CorsConfiguration cors = customConfig.corsConfigurationSource()
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/users/register"));

        assertNotNull(cors);
        assertEquals(
                List.of("https://miniudaan.vercel.app", "http://localhost:5173"),
                cors.getAllowedOrigins()
        );
    }
}
