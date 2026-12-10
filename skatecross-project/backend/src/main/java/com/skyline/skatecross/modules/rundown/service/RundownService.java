package com.skyline.skatecross.modules.rundown.service;

import com.skyline.skatecross.modules.rundown.dto.RundownItemRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownItemResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownResponseDto;
import com.skyline.skatecross.modules.rundown.dto.RundownReviewRequestDto;
import com.skyline.skatecross.modules.rundown.dto.RundownSubmitRequestDto;

public interface RundownService {

    RundownResponseDto getOrCreateEventRundown(Long eventId);

    RundownItemResponseDto addRundownItem(Long rundownId, RundownItemRequestDto request);

    RundownItemResponseDto updateRundownItem(Long rundownId, Long itemId, RundownItemRequestDto request);

    void deleteRundownItem(Long rundownId, Long itemId);

    RundownResponseDto submitRundown(Long rundownId, RundownSubmitRequestDto request);

    RundownResponseDto reviewRundown(Long rundownId, RundownReviewRequestDto request);
}