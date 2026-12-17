package com.skyline.skatecross.modules.rundown.service;

import com.skyline.skatecross.modules.event.entity.Event;
import com.skyline.skatecross.modules.event.repository.EventRepository;
import com.skyline.skatecross.modules.rundown.dto.RundownItemRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownItemResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownReviewRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownSubmitRequestDto;
import com.skyline.skatecross.modules.rundown.entity.Rundown;
import com.skyline.skatecross.modules.rundown.entity.RundownItem;
import com.skyline.skatecross.modules.rundown.entity.RundownReview;
import com.skyline.skatecross.modules.rundown.mapper.RundownMapper;
import com.skyline.skatecross.modules.rundown.repository.RundownItemRepository;
import com.skyline.skatecross.modules.rundown.repository.RundownRepository;
import com.skyline.skatecross.modules.rundown.repository.RundownReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class RundownServiceImpl implements RundownService {

    @Autowired
    private RundownRepository rundownRepository;

    @Autowired
    private RundownItemRepository rundownItemRepository;

    @Autowired
    private RundownReviewRepository rundownReviewRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RundownMapper rundownMapper;

    @Override
    @Transactional
    public RundownResponseDto getOrCreateEventRundown(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event tidak ditemukan dengan ID: " + eventId));

        // Sesuai flowchart: Panitia membuka event yang sudah memiliki kategori
        if (event.getCategories() == null || event.getCategories().isEmpty()) {
            throw new IllegalStateException("Event belum memiliki kategori lomba. Tambahkan kategori terlebih dahulu sebelum menyusun rundown.");
        }

        Rundown rundown = rundownRepository.findFirstByEventIdOrderByIdDesc(eventId)
                .orElseGet(() -> {
                    Rundown newRundown = new Rundown();
                    newRundown.setEventId(eventId);
                    newRundown.setRevisionNumber(1);
                    newRundown.setStatus("DRAFT");
                    return rundownRepository.save(newRundown);
                });

        List<RundownItem> orderedItems = rundownItemRepository
                .findByRundownIdOrderByStartsAtAscSequenceNoAsc(rundown.getId());

        return rundownMapper.toResponseDto(rundown, orderedItems);
    }

    @Override
    @Transactional
    public RundownItemResponseDto addRundownItem(Long rundownId, RundownItemRequestDto request) {
        Rundown rundown = findRundownOrThrow(rundownId);
        validateEditableStatus(rundown);
        validateAgendaRules(rundown, request, null);

        RundownItem item = rundownMapper.toItemEntity(request, rundown);
        RundownItem savedItem = rundownItemRepository.save(item);
        return rundownMapper.toItemResponseDto(savedItem);
    }

    @Override
    @Transactional
    public RundownItemResponseDto updateRundownItem(Long rundownId, Long itemId, RundownItemRequestDto request) {
        Rundown rundown = findRundownOrThrow(rundownId);
        validateEditableStatus(rundown);

        RundownItem existingItem = rundownItemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Agenda rundown tidak ditemukan dengan ID: " + itemId));

        if (!existingItem.getRundown().getId().equals(rundownId)) {
            throw new IllegalArgumentException("Agenda tersebut bukan bagian dari rundown ID: " + rundownId);
        }

        validateAgendaRules(rundown, request, itemId);

        rundownMapper.updateItemEntity(existingItem, request);
        RundownItem updatedItem = rundownItemRepository.save(existingItem);
        return rundownMapper.toItemResponseDto(updatedItem);
    }

    @Override
    @Transactional
    public void deleteRundownItem(Long rundownId, Long itemId) {
        Rundown rundown = findRundownOrThrow(rundownId);
        validateEditableStatus(rundown);

        RundownItem existingItem = rundownItemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Agenda rundown tidak ditemukan dengan ID: " + itemId));

        if (!existingItem.getRundown().getId().equals(rundownId)) {
            throw new IllegalArgumentException("Agenda tersebut bukan bagian dari rundown ID: " + rundownId);
        }

        rundownItemRepository.delete(existingItem);
    }

    @Override
    @Transactional
    public RundownResponseDto submitRundown(Long rundownId, RundownSubmitRequestDto request) {
        Rundown rundown = findRundownOrThrow(rundownId);
        validateEditableStatus(rundown);

        List<RundownItem> orderedItems = rundownItemRepository
                .findByRundownIdOrderByStartsAtAscSequenceNoAsc(rundownId);

        if (orderedItems.isEmpty()) {
            throw new IllegalStateException("Rundown tidak dapat diajukan karena belum memiliki agenda.");
        }

        // Jika sebelumnya ditolak (REVISION), naikkan nomor revisi saat diajukan kembali
        if ("REVISION".equalsIgnoreCase(rundown.getStatus())) {
            int currentRev = rundown.getRevisionNumber() != null ? rundown.getRevisionNumber() : 1;
            rundown.setRevisionNumber(currentRev + 1);
        }

        rundown.setStatus("SUBMITTED");
        rundown.setSubmittedByUserId(request.getSubmittedByUserId());
        rundown.setSubmittedAt(OffsetDateTime.now());

        Rundown savedRundown = rundownRepository.save(rundown);
        return rundownMapper.toResponseDto(savedRundown, orderedItems);
    }

    @Override
    @Transactional
    public RundownResponseDto reviewRundown(Long rundownId, RundownReviewRequestDto request) {
        Rundown rundown = findRundownOrThrow(rundownId);

        if (!"SUBMITTED".equalsIgnoreCase(rundown.getStatus())) {
            throw new IllegalStateException("Rundown hanya dapat direview jika berstatus SUBMITTED. Status saat ini: " + rundown.getStatus());
        }

        String decision = request.getDecision().trim().toUpperCase();
        if ("REJECTED".equals(decision) && (request.getNotes() == null || request.getNotes().trim().isEmpty())) {
            throw new IllegalArgumentException("Catatan revisi wajib diisi jika rundown ditolak.");
        }

        // Simpan riwayat pemeriksaan ke tabel rundown_reviews
        RundownReview review = new RundownReview();
        review.setRundown(rundown);
        review.setReviewedByUserId(request.getReviewedByUserId());
        review.setDecision(decision);
        review.setNotes(request.getNotes());
        review.setReviewedAt(OffsetDateTime.now());
        rundownReviewRepository.save(review);

        // Perbarui status rundown sesuai keputusan Ketua Event / Owner
        if ("APPROVED".equals(decision)) {
            rundown.setStatus("APPROVED");
        } else {
            rundown.setStatus("REVISION");
        }

        Rundown updatedRundown = rundownRepository.save(rundown);
        rundown.getReviews().add(0, review);

        List<RundownItem> orderedItems = rundownItemRepository
                .findByRundownIdOrderByStartsAtAscSequenceNoAsc(rundownId);

        return rundownMapper.toResponseDto(updatedRundown, orderedItems);
    }

    // --- Helper Methods ---

    private Rundown findRundownOrThrow(Long rundownId) {
        return rundownRepository.findById(rundownId)
                .orElseThrow(() -> new RuntimeException("Rundown tidak ditemukan dengan ID: " + rundownId));
    }

    private void validateEditableStatus(Rundown rundown) {
        String status = rundown.getStatus();
        if (!"DRAFT".equalsIgnoreCase(status) && !"REVISION".equalsIgnoreCase(status)) {
            throw new IllegalStateException("Agenda rundown tidak dapat diubah saat status rundown adalah: " + status);
        }
    }

    private void validateAgendaRules(Rundown rundown, RundownItemRequestDto request, Long excludeItemId) {
        // 1. Validasi rentang waktu
        if (!request.getEndsAt().isAfter(request.getStartsAt())) {
            throw new IllegalArgumentException("Waktu selesai agenda harus lebih akhir dari waktu mulai.");
        }

        // 2. Validasi kategori (jika diisi, harus milik event yang sama)
        if (request.getCategoryId() != null) {
            Event event = eventRepository.findById(rundown.getEventId())
                    .orElseThrow(() -> new RuntimeException("Event tidak ditemukan dengan ID: " + rundown.getEventId()));

            boolean categoryValid = event.getCategories().stream()
                    .anyMatch(cat -> cat.getId().equals(request.getCategoryId()));

            if (!categoryValid) {
                throw new IllegalArgumentException("Kategori dengan ID " + request.getCategoryId() + " tidak terdaftar pada event ini.");
            }
        }

        // 3. Validasi ketersediaan petugas (PJ Agenda)
        boolean staffConflict = rundownItemRepository.existsStaffConflict(
                rundown.getId(),
                request.getAssignedStaffId(),
                request.getStartsAt(),
                request.getEndsAt(),
                excludeItemId
        );
        if (staffConflict) {
            throw new IllegalStateException("Petugas / PJ agenda sudah bertugas pada rentang waktu tersebut. Sesuaikan waktu atau petugas.");
        }

        // 4. Validasi ketersediaan area pelaksanaan
        boolean areaConflict = rundownItemRepository.existsAreaConflict(
                rundown.getId(),
                request.getArea(),
                request.getStartsAt(),
                request.getEndsAt(),
                excludeItemId
        );
        if (areaConflict) {
            throw new IllegalStateException("Area pelaksanaan '" + request.getArea() + "' sudah digunakan pada rentang waktu tersebut. Sesuaikan waktu atau area.");
        }
    }
}