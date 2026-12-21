package com.skyline.skatecross.modules.rundown.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

public class RundownReviewRequestDto {

    private Long reviewedByUserId;

    @NotBlank(message = "Keputusan review wajib diisi")
    @Pattern(
        regexp = "^(APPROVED|REJECTED|approved|rejected)$",
        message = "Keputusan harus 'APPROVED' atau 'REJECTED'"
    )
    private String decision;

    private String notes;

    public RundownReviewRequestDto() {}

    // --- Getters & Setters ---
    public Long getReviewedByUserId() {
        return reviewedByUserId;
    }

    public void setReviewedByUserId(Long reviewedByUserId) {
        this.reviewedByUserId = reviewedByUserId;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
