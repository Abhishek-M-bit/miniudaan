
package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.entity.Role;
import com.udaan.udaan_backend.entity.User;
import com.udaan.udaan_backend.entity.UserResponse;
import com.udaan.udaan_backend.security.JwtService;
import com.udaan.udaan_backend.service.UserService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final JwtService jwtService;

    public UserController(UserService userService,
                          JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    // REGISTER
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @RequestBody RegisterRequest request) {

        User user = new User();
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPassword(request.password());
        user.setRole(request.role());

        User savedUser = userService.registerUser(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toUserResponse(savedUser));
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> loginUser(
            @RequestBody LoginRequest request) {

        User user = userService.loginUser(
                request.email(), request.password());

        String effectiveRole = Role.resolveEffectiveRole(user.getRole());
        String token = jwtService.generateToken(user.getEmail(), effectiveRole);

        return ResponseEntity.ok(
                new LoginResponse(
                        token,
                        "Bearer",
                        toUserResponse(user)
                )
        );
    }

    // GET LOGGED-IN USER PROFILE
    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile(
            Authentication authentication) {

        String email = authentication.getName();

        User user = userService.getUserProfile(email);

        return ResponseEntity.ok(toUserResponse(user));
    }

    // UPDATE LOGGED-IN USER ACCOUNT NAME
    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(
            @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        User updated = userService.updateUserProfile(
                authentication.getName(),
                request.fullName()
        );

        return ResponseEntity.ok(toUserResponse(updated));
    }

    // CHANGE LOGGED-IN USER PASSWORD
    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        userService.changePassword(
                authentication.getName(),
                request.currentPassword(),
                request.newPassword()
        );

        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }

    // Convert User entity to safe response
    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                Role.resolveEffectiveRole(user.getRole())
        );
    }

    public record RegisterRequest(String fullName, String email, String password, String role) {}

    public record UpdateProfileRequest(String fullName) {}

    public record ChangePasswordRequest(String currentPassword, String newPassword) {}

    public record LoginRequest(String email, String password) {}

    public record LoginResponse(
            String token,
            String tokenType,
            UserResponse user) {}
}
