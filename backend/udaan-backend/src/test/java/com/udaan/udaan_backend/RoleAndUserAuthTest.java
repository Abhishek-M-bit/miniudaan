package com.udaan.udaan_backend;

import com.udaan.udaan_backend.controller.UserController;
import com.udaan.udaan_backend.controller.UserController.LoginRequest;
import com.udaan.udaan_backend.controller.UserController.LoginResponse;
import com.udaan.udaan_backend.controller.UserController.RegisterRequest;
import com.udaan.udaan_backend.entity.Role;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.entity.UserResponse;
import com.udaan.udaan_backend.repository.UserRepository;
import com.udaan.udaan_backend.security.JwtService;
import com.udaan.udaan_backend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleAndUserAuthTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;
    private JwtService jwtService;
    private UserController userController;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
        jwtService = new JwtService();
        // 32-byte Base64 test key
        ReflectionTestUtils.setField(jwtService, "secret", "dWRhYW4tdGVzdC1qd3Qtc2VjcmV0LWtleS0xMjM0NTY3ODkwMTI=");
        ReflectionTestUtils.setField(jwtService, "expiration", 86400000L);
        userController = new UserController(userService, jwtService);
    }

    @Test
    void singerRegistrationAndLoginReturnSingerRoleAndJwt() {
        when(userRepository.existsByEmail("meera@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 1L);
            return u;
        });

        ResponseEntity<UserResponse> regResponse = userController.registerUser(
                new RegisterRequest("Meera Nair", "meera@example.com", "secret123", "singer")
        );

        assertEquals(HttpStatus.CREATED, regResponse.getStatusCode());
        assertNotNull(regResponse.getBody());
        assertEquals("SINGER", regResponse.getBody().role());

        User persisted = new User();
        ReflectionTestUtils.setField(persisted, "id", 1L);
        persisted.setFullName("Meera Nair");
        persisted.setEmail("meera@example.com");
        persisted.setPassword(new BCryptPasswordEncoder().encode("secret123"));
        persisted.setRole("SINGER");

        when(userRepository.findByEmail("meera@example.com")).thenReturn(Optional.of(persisted));

        ResponseEntity<LoginResponse> loginResponse = userController.loginUser(
                new LoginRequest("meera@example.com", "secret123")
        );

        assertEquals(HttpStatus.OK, loginResponse.getStatusCode());
        assertNotNull(loginResponse.getBody());
        assertEquals("SINGER", loginResponse.getBody().user().role());
        assertTrue(jwtService.isTokenValid(loginResponse.getBody().token()));
        assertEquals("SINGER", jwtService.extractRole(loginResponse.getBody().token()));
    }

    @Test
    void organizerRegistrationAndLoginReturnOrganizerRoleAndJwt() {
        when(userRepository.existsByEmail("kala@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 2L);
            return u;
        });

        ResponseEntity<UserResponse> regResponse = userController.registerUser(
                new RegisterRequest("Kala Manch", "kala@example.com", "secret123", "ORGANIZER")
        );

        assertEquals(HttpStatus.CREATED, regResponse.getStatusCode());
        assertNotNull(regResponse.getBody());
        assertEquals("ORGANIZER", regResponse.getBody().role());

        User persisted = new User();
        ReflectionTestUtils.setField(persisted, "id", 2L);
        persisted.setFullName("Kala Manch");
        persisted.setEmail("kala@example.com");
        persisted.setPassword(new BCryptPasswordEncoder().encode("secret123"));
        persisted.setRole("ORGANIZER");

        when(userRepository.findByEmail("kala@example.com")).thenReturn(Optional.of(persisted));

        ResponseEntity<LoginResponse> loginResponse = userController.loginUser(
                new LoginRequest("kala@example.com", "secret123")
        );

        assertEquals(HttpStatus.OK, loginResponse.getStatusCode());
        assertNotNull(loginResponse.getBody());
        assertEquals("ORGANIZER", loginResponse.getBody().user().role());
        assertEquals("ORGANIZER", jwtService.extractRole(loginResponse.getBody().token()));
    }

    @Test
    void publicRegistrationRejectsAdminOrMissingRole() {
        User adminAttempt = new User();
        adminAttempt.setFullName("Admin Wannabe");
        adminAttempt.setEmail("admin@example.com");
        adminAttempt.setPassword("secret123");
        adminAttempt.setRole("ADMIN");

        assertThrows(IllegalArgumentException.class, () -> userService.registerUser(adminAttempt));

        User missingRole = new User();
        missingRole.setFullName("No Role");
        missingRole.setEmail("norole@example.com");
        missingRole.setPassword("secret123");
        missingRole.setRole("");

        assertThrows(IllegalArgumentException.class, () -> userService.registerUser(missingRole));
    }

    @Test
    void legacyUserRoleMapsSafelyToSingerNeverOrganizer() {
        assertEquals("SINGER", Role.resolveEffectiveRole("USER"));
        assertEquals("SINGER", Role.resolveEffectiveRole("user"));
        assertEquals("SINGER", Role.resolveEffectiveRole(null));
        assertEquals("SINGER", Role.resolveEffectiveRole("  "));
        assertEquals("ORGANIZER", Role.resolveEffectiveRole("organizer"));
        assertEquals("ADMIN", Role.resolveEffectiveRole("ADMIN"));
    }
}
