package com.skyline.skatecross.modules.rundown.dto;

import java.time.OffsetDateTime;

public class RundownReviewResponseDto {

    private Long id;
    private Long reviewedByUserId;
    private String decision;
    private String notes;
    private OffsetDateTime reviewedAt;

    public RundownReviewResponseDto() {
    }

    // --- Getters & Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReviewedByUserId() { return reviewedByUserId; }
    public void setReviewedByUserId(Long reviewedByUserId) { this.reviewedByUserId = reviewedByUserId; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public OffsetDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(OffsetDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
}