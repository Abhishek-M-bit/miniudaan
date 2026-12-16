package com.udaan.udaan_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "saved_opportunities",
        uniqueConstraints = @UniqueConstraint(columnNames = {"opportunity_id", "singer_email"})
)
public class SavedOpportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opportunity_id", nullable = false)
    private Opportunity opportunity;

    @Column(name = "singer_email", nullable = false)
    private String singerEmail;

    private LocalDateTime savedAt;

    public SavedOpportunity() {
    }

    public Long getId() {
        return id;
    }

    public Opportunity getOpportunity() {
        return opportunity;
    }

    public void setOpportunity(Opportunity opportunity) {
        this.opportunity = opportunity;
    }

    public String getSingerEmail() {
        return singerEmail;
    }

    public void setSingerEmail(String singerEmail) {
        this.singerEmail = singerEmail;
    }

    public LocalDateTime getSavedAt() {
        return savedAt;
    }

    public void setSavedAt(LocalDateTime savedAt) {
        this.savedAt = savedAt;
    }
}
