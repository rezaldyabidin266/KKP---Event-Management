package com.skyline.skatecross.modules.rundown.controller;

import com.skyline.skatecross.modules.rundown.dto.RundownItemRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownItemResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownReviewRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownSubmitRequestDto;
import com.skyline.skatecross.modules.rundown.service.RundownService;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Rundown Management", description = "API untuk mengelola Rundown")
public class RundownController {

    @Autowired
    private RundownService rundownService;

    // 1. Buka atau buat draf rundown untuk event yang sudah memiliki kategori
    @GetMapping("/events/{eventId}/rundown")
    public ResponseEntity<RundownResponseDto> getOrCreateEventRundown(@PathVariable Long eventId) {
        return ResponseEntity.ok(rundownService.getOrCreateEventRundown(eventId));
    }

    // 2. Tambahkan satu baris agenda ke dalam rundown
    @PostMapping("/rundowns/{rundownId}/items")
    public ResponseEntity<RundownItemResponseDto> addRundownItem(
            @PathVariable Long rundownId,
            @Valid @RequestBody RundownItemRequestDto request) {
        RundownItemResponseDto created = rundownService.addRundownItem(rundownId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // 3. Ubah agenda (misal penyesuaian waktu/petugas/area atau perbaikan saat revisi)
    @PutMapping("/rundowns/{rundownId}/items/{itemId}")
    public ResponseEntity<RundownItemResponseDto> updateRundownItem(
            @PathVariable Long rundownId,
            @PathVariable Long itemId,
            @Valid @RequestBody RundownItemRequestDto request) {
        return ResponseEntity.ok(rundownService.updateRundownItem(rundownId, itemId, request));
    }

    // 4. Hapus agenda dari draf rundown
    @DeleteMapping("/rundowns/{rundownId}/items/{itemId}")
    public ResponseEntity<Void> deleteRundownItem(
            @PathVariable Long rundownId,
            @PathVariable Long itemId) {
        rundownService.deleteRundownItem(rundownId, itemId);
        return ResponseEntity.noContent().build();
    }

    // 5. Panitia mengajukan rundown kepada Ketua Event / Owner
    @PostMapping("/rundowns/{rundownId}/submit")
    public ResponseEntity<RundownResponseDto> submitRundown(
            @PathVariable Long rundownId,
            @Valid @RequestBody RundownSubmitRequestDto request) {
        return ResponseEntity.ok(rundownService.submitRundown(rundownId, request));
    }

    // 6. Ketua Event / Owner menyetujui atau menolak rundown disertai catatan
    @PostMapping("/rundowns/{rundownId}/reviews")
    public ResponseEntity<RundownResponseDto> reviewRundown(
            @PathVariable Long rundownId,
            @Valid @RequestBody RundownReviewRequestDto request) {
        return ResponseEntity.ok(rundownService.reviewRundown(rundownId, request));
    }
}