
package com.udaan.udaan_backend.entity;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String role
) {}
