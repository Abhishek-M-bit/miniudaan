package com.udaan.udaan_backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name = "talents")
public class Talent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String talentName;

    @Column(length = 1000)
    private String description;

    private String category;

    private String achievement;

    private String email;

    // Additive Professional Singer Portfolio fields (nullable for existing records)
    private String city;

    @Column(length = 300)
    private String headline;

    @Column(length = 3000)
    private String about;

    @Column(length = 500)
    private String genres;

    @Column(length = 500)
    private String languages;

    private String vocalStyle;

    @Enumerated(EnumType.STRING)
    private ExperienceLevel experienceLevel;

    @Column(length = 2000)
    private String experienceSummary;

    @Enumerated(EnumType.STRING)
    private AvailabilityStatus availability;

    private Boolean portfolioPublic;

    @JsonIgnore
    private String profilePhotoStorageKey;

    @JsonIgnore
    private String profilePhotoFilename;

    @JsonIgnore
    private String profilePhotoContentType;

    @JsonIgnore
    private Long profilePhotoSize;

    private LocalDateTime portfolioUpdatedAt;

    public Talent() {
    }

    public Long getId() {
        return id;
    }

    public String getTalentName() {
        return talentName;
    }

    public void setTalentName(String talentName) {
        this.talentName = talentName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getAchievement() {
        return achievement;
    }

    public void setAchievement(String achievement) {
        this.achievement = achievement;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getAbout() {
        return about;
    }

    public void setAbout(String about) {
        this.about = about;
    }

    public String getGenres() {
        return genres;
    }

    public void setGenres(String genres) {
        this.genres = genres;
    }

    public String getLanguages() {
        return languages;
    }

    public void setLanguages(String languages) {
        this.languages = languages;
    }

    public String getVocalStyle() {
        return vocalStyle;
    }

    public void setVocalStyle(String vocalStyle) {
        this.vocalStyle = vocalStyle;
    }

    public ExperienceLevel getExperienceLevel() {
        return experienceLevel;
    }

    public void setExperienceLevel(ExperienceLevel experienceLevel) {
        this.experienceLevel = experienceLevel;
    }

    public String getExperienceSummary() {
        return experienceSummary;
    }

    public void setExperienceSummary(String experienceSummary) {
        this.experienceSummary = experienceSummary;
    }

    public AvailabilityStatus getAvailability() {
        return availability;
    }

    public void setAvailability(AvailabilityStatus availability) {
        this.availability = availability;
    }

    public Boolean getPortfolioPublic() {
        return portfolioPublic;
    }

    public void setPortfolioPublic(Boolean portfolioPublic) {
        this.portfolioPublic = portfolioPublic;
    }

    public boolean isEffectivePublic() {
        // Legacy profiles created prior to visibility controls remain discoverable until marked private.
        return !Boolean.FALSE.equals(portfolioPublic);
    }

    public String getProfilePhotoStorageKey() {
        return profilePhotoStorageKey;
    }

    public void setProfilePhotoStorageKey(String profilePhotoStorageKey) {
        this.profilePhotoStorageKey = profilePhotoStorageKey;
    }

    public String getProfilePhotoFilename() {
        return profilePhotoFilename;
    }

    public void setProfilePhotoFilename(String profilePhotoFilename) {
        this.profilePhotoFilename = profilePhotoFilename;
    }

    public String getProfilePhotoContentType() {
        return profilePhotoContentType;
    }

    public void setProfilePhotoContentType(String profilePhotoContentType) {
        this.profilePhotoContentType = profilePhotoContentType;
    }

    public Long getProfilePhotoSize() {
        return profilePhotoSize;
    }

    public void setProfilePhotoSize(Long profilePhotoSize) {
        this.profilePhotoSize = profilePhotoSize;
    }

    public LocalDateTime getPortfolioUpdatedAt() {
        return portfolioUpdatedAt;
    }

    public void setPortfolioUpdatedAt(LocalDateTime portfolioUpdatedAt) {
        this.portfolioUpdatedAt = portfolioUpdatedAt;
    }
}
