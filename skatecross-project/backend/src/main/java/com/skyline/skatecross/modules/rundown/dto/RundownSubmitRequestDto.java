package com.skyline.skatecross.modules.rundown.dto;

import javax.validation.constraints.NotNull;

public class RundownSubmitRequestDto {

    @NotNull(message = "ID panitia pengaju wajib diisi")
    private Long submittedByUserId;

    public RundownSubmitRequestDto() {
    }

    // --- Getters & Setters ---
    public Long getSubmittedByUserId() { return submittedByUserId; }
    public void setSubmittedByUserId(Long submittedByUserId) { this.submittedByUserId = submittedByUserId; }
}