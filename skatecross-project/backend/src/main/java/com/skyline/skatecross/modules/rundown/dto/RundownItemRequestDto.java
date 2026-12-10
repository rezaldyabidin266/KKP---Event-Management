package com.skyline.skatecross.modules.rundown.dto;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.OffsetDateTime;

public class RundownItemRequestDto {

    private Long categoryId;

    @NotNull(message = "Nomor urut agenda wajib diisi")
    @Min(value = 1, message = "Nomor urut minimal 1")
    private Integer sequenceNo;

    @NotBlank(message = "Judul agenda wajib diisi")
    @Size(max = 180, message = "Judul agenda maksimal 180 karakter")
    private String title;

    @NotBlank(message = "Tahap pertandingan wajib diisi")
    @Size(max = 25, message = "Tahap pertandingan maksimal 25 karakter")
    private String phase;

    @NotNull(message = "Waktu mulai agenda wajib diisi")
    private OffsetDateTime startsAt;

    @NotNull(message = "Waktu selesai agenda wajib diisi")
    private OffsetDateTime endsAt;

    @NotBlank(message = "Area pelaksanaan wajib diisi")
    @Size(max = 160, message = "Nama area maksimal 160 karakter")
    private String area;

    @NotNull(message = "Petugas / PJ agenda wajib dipilih")
    private Long assignedStaffId;

    private String notes;

    public RundownItemRequestDto() {
    }

    // --- Getters & Setters ---
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public Integer getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(Integer sequenceNo) { this.sequenceNo = sequenceNo; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public OffsetDateTime getStartsAt() { return startsAt; }
    public void setStartsAt(OffsetDateTime startsAt) { this.startsAt = startsAt; }

    public OffsetDateTime getEndsAt() { return endsAt; }
    public void setEndsAt(OffsetDateTime endsAt) { this.endsAt = endsAt; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public Long getAssignedStaffId() { return assignedStaffId; }
    public void setAssignedStaffId(Long assignedStaffId) { this.assignedStaffId = assignedStaffId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}