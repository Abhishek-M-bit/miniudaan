package com.udaan.udaan_backend.entity;

public record TalentDiscoveryResponse(
        Long id,
        String talentName,
        String description,
        String category,
        String achievement,
        String creatorName,
        String city,
        String headline,
        String genres,
        String languages,
        String vocalStyle,
        String experienceLevel,
        String availability,
        boolean hasPhoto,
        String photoUrl,
        long audioCount,
        long videoCount
) {}
