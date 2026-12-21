package com.skyline.skatecross.modules.event.controller;

import com.skyline.skatecross.common.security.AccessService;
import com.skyline.skatecross.modules.event.dto.EventResponseDto;
import com.skyline.skatecross.modules.event.mapper.EventMapper;
import com.skyline.skatecross.modules.event.repository.EventRepository;
import java.util.*;
import javax.validation.Valid;
import javax.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class EventWorkspaceController {

    public static class Assignment {

        @NotNull
        @Positive
        public Long userId;

        @NotBlank
        @Pattern(regexp = "OWNER|EVENT_CHAIR|STAFF")
        public String roleCode;
    }

    public static class Status {

        @NotBlank
        @Pattern(regexp = "PUBLISHED|COMPLETED|CANCELLED")
        public String status;
    }

    private final com.skyline.skatecross.modules.event.service.EventWorkspaceService service;

    public EventWorkspaceController(
        com.skyline.skatecross.modules.event.service.EventWorkspaceService service
    ) {
        this.service = service;
    }

    @GetMapping("/api/catalog/events")
    public List<EventResponseDto> catalog() {
        return service.catalog();
    }

    @GetMapping("/api/v1/workspace")
    public Map<String, Object> workspace() {
        return service.workspace();
    }

    @PatchMapping("/api/v1/events/{id}/status")
    public void status(@PathVariable long id, @Valid @RequestBody Status request) {
        service.status(id, request.status);
    }

    @PostMapping("/api/v1/events/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public void assign(@PathVariable long id, @Valid @RequestBody Assignment request) {
        service.assign(id, request.userId, request.roleCode);
    }
}
