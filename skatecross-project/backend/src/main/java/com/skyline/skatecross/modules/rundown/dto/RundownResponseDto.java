package com.skyline.skatecross.modules.rundown.dto;

import java.time.OffsetDateTime;
import java.util.List;

public class RundownResponseDto {

    private Long id;
    private Long eventId;
    private Integer revisionNumber;
    private String status;
    private Long submittedByUserId;
    private OffsetDateTime submittedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private List<RundownItemResponseDto> items;
    private List<RundownReviewResponseDto> reviews;

    public RundownResponseDto() {
    }

    // --- Getters & Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public Integer getRevisionNumber() { return revisionNumber; }
    public void setRevisionNumber(Integer revisionNumber) { this.revisionNumber = revisionNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getSubmittedByUserId() { return submittedByUserId; }
    public void setSubmittedByUserId(Long submittedByUserId) { this.submittedByUserId = submittedByUserId; }

    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime submittedAt) { this.submittedAt = submittedAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<RundownItemResponseDto> getItems() { return items; }
    public void setItems(List<RundownItemResponseDto> items) { this.items = items; }

    public List<RundownReviewResponseDto> getReviews() { return reviews; }
    public void setReviews(List<RundownReviewResponseDto> reviews) { this.reviews = reviews; }
}