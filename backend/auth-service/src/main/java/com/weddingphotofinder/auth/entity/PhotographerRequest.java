package com.weddingphotofinder.auth.entity;

import com.weddingphotofinder.auth.enums.PhotographerApplicationStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "photographer_requests")
public class PhotographerRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(name = "portfolio_url", length = 500)
    private String portfolioUrl;

    @Column(name = "experience_years")
    private Integer experienceYears;

    @Enumerated(EnumType.STRING)
    @Column(name = "application_status", nullable = false, length = 20)
    private PhotographerApplicationStatus applicationStatus =
            PhotographerApplicationStatus.PENDING;

    @Column(name = "review_message", length = 500)
    private String reviewMessage;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public PhotographerRequest() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;

        if (applicationStatus == null) {
            applicationStatus = PhotographerApplicationStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void approve(UUID adminId, String message) {
        this.applicationStatus = PhotographerApplicationStatus.APPROVED;
        this.reviewedBy = adminId;
        this.reviewMessage = message;
        this.reviewedAt = Instant.now();
    }

    public void reject(UUID adminId, String message) {
        this.applicationStatus = PhotographerApplicationStatus.REJECTED;
        this.reviewedBy = adminId;
        this.reviewMessage = message;
        this.reviewedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPortfolioUrl() {
        return portfolioUrl;
    }

    public void setPortfolioUrl(String portfolioUrl) {
        this.portfolioUrl = portfolioUrl;
    }

    public Integer getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(Integer experienceYears) {
        this.experienceYears = experienceYears;
    }

    public PhotographerApplicationStatus getApplicationStatus() {
        return applicationStatus;
    }

    public String getReviewMessage() {
        return reviewMessage;
    }

    public UUID getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}