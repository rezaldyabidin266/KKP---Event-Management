package com.skyline.skatecross.modules.rundown.mapper;

import com.skyline.skatecross.modules.rundown.dto.RundownItemRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownItemResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownReviewResponseDto;
import com.skyline.skatecross.modules.rundown.entity.Rundown;
import com.skyline.skatecross.modules.rundown.entity.RundownItem;
import com.skyline.skatecross.modules.rundown.entity.RundownReview;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class RundownMapper {

    public RundownItem toItemEntity(RundownItemRequestDto dto, Rundown rundown) {
        if (dto == null) {
            return null;
        }
        RundownItem item = new RundownItem();
        item.setRundown(rundown);
        updateItemEntity(item, dto);
        return item;
    }

    public void updateItemEntity(RundownItem item, RundownItemRequestDto dto) {
        item.setCategoryId(dto.getCategoryId());
        item.setSequenceNo(dto.getSequenceNo());
        item.setTitle(dto.getTitle().trim());
        item.setPhase(dto.getPhase().trim().toUpperCase());
        item.setStartsAt(dto.getStartsAt());
        item.setEndsAt(dto.getEndsAt());
        item.setArea(dto.getArea().trim());
        item.setAssignedStaffId(dto.getAssignedStaffId());
        item.setNotes(dto.getNotes());
    }

    public RundownItemResponseDto toItemResponseDto(RundownItem entity) {
        if (entity == null) {
            return null;
        }
        RundownItemResponseDto dto = new RundownItemResponseDto();
        dto.setId(entity.getId());
        dto.setCategoryId(entity.getCategoryId());
        dto.setSequenceNo(entity.getSequenceNo());
        dto.setTitle(entity.getTitle());
        dto.setPhase(entity.getPhase());
        dto.setStartsAt(entity.getStartsAt());
        dto.setEndsAt(entity.getEndsAt());
        dto.setArea(entity.getArea());
        dto.setAssignedStaffId(entity.getAssignedStaffId());
        dto.setNotes(entity.getNotes());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }

    public RundownReviewResponseDto toReviewResponseDto(RundownReview entity) {
        if (entity == null) {
            return null;
        }
        RundownReviewResponseDto dto = new RundownReviewResponseDto();
        dto.setId(entity.getId());
        dto.setReviewedByUserId(entity.getReviewedByUserId());
        dto.setDecision(entity.getDecision());
        dto.setNotes(entity.getNotes());
        dto.setReviewedAt(entity.getReviewedAt());
        return dto;
    }

    public RundownResponseDto toResponseDto(Rundown entity, List<RundownItem> orderedItems) {
        if (entity == null) {
            return null;
        }
        RundownResponseDto dto = new RundownResponseDto();
        dto.setId(entity.getId());
        dto.setEventId(entity.getEventId());
        dto.setRevisionNumber(entity.getRevisionNumber());
        dto.setStatus(entity.getStatus());
        dto.setSubmittedByUserId(entity.getSubmittedByUserId());
        dto.setSubmittedAt(entity.getSubmittedAt());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());

        if (orderedItems != null) {
            dto.setItems(orderedItems.stream()
                    .map(this::toItemResponseDto)
                    .collect(Collectors.toList()));
        } else {
            dto.setItems(Collections.emptyList());
        }

        if (entity.getReviews() != null) {
            dto.setReviews(entity.getReviews().stream()
                    .map(this::toReviewResponseDto)
                    .collect(Collectors.toList()));
        } else {
            dto.setReviews(Collections.emptyList());
        }

        return dto;
    }
}