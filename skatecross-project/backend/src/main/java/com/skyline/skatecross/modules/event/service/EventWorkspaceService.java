package com.skyline.skatecross.modules.event.service;

import com.skyline.skatecross.common.security.AccessService;
import com.skyline.skatecross.modules.event.dto.EventResponseDto;
import com.skyline.skatecross.modules.event.mapper.EventMapper;
import com.skyline.skatecross.modules.event.repository.EventRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventWorkspaceService {

    private final AccessService access;
    private final JdbcTemplate db;
    private final EventRepository events;
    private final EventMapper mapper;

    public EventWorkspaceService(
        AccessService access,
        JdbcTemplate db,
        EventRepository events,
        EventMapper mapper
    ) {
        this.access = access;
        this.db = db;
        this.events = events;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<EventResponseDto> catalog() {
        List<EventResponseDto> out = new ArrayList<>();
        events
            .findAll()
            .stream()
            .filter(e -> "PUBLISHED".equals(e.getStatus()))
            .forEach(e -> out.add(mapper.toResponseDto(e)));
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> workspace() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("user", access.current());
        out.put(
            "permissions",
            db.queryForList(
                "SELECT a.page_key,a.can_view,a.can_create,a.can_edit,a.can_approve FROM role_access a JOIN users u ON u.role_id=a.role_id WHERE u.id=?",
                access.current().getId()
            )
        );
        Integer canManage = db.queryForObject(
            "SELECT count(*) FROM role_access a JOIN users u ON u.role_id=a.role_id WHERE u.id=? AND a.page_key='EVENT_MANAGEMENT' AND a.can_view=true",
            Integer.class,
            access.current().getId()
        );
        if (access.admin() || (canManage != null && canManage > 0)) {
            out.put(
                "staff",
                db.queryForList(
                    "SELECT u.id,u.full_name FROM users u JOIN roles r ON r.id=u.role_id WHERE u.is_active=true AND r.is_active=true AND r.code<>'PARTICIPANT' ORDER BY u.full_name"
                )
            );
        } else out.put("staff", Collections.emptyList());
        return out;
    }

    @Transactional
    public void status(long id, String status) {
        access.event(id, "EVENT_MANAGEMENT", "EDIT");
        int changed = db.update(
            "UPDATE events SET status=? WHERE id=? AND ((status='DRAFT' AND ?='PUBLISHED') OR (status='PUBLISHED' AND ? IN ('COMPLETED','CANCELLED')))",
            status,
            id,
            status,
            status
        );
        if (changed == 0) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Perubahan status event tidak diizinkan"
        );
    }

    @Transactional
    public void assign(long eventId, long userId, String roleCode) {
        access.event(eventId, "EVENT_MANAGEMENT", "EDIT");
        if (
            !access.admin() && !"OWNER".equals(access.current().getRoleCode())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Penugasan umum dikelola administrator atau Owner event"
        );
        List<String> roles = db.queryForList(
            "SELECT r.code FROM users u JOIN roles r ON r.id=u.role_id WHERE u.id=? AND u.is_active=true AND r.is_active=true",
            String.class,
            userId
        );
        if (
            roles.isEmpty() || "PARTICIPANT".equals(roles.get(0))
        ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pilih akun panitia aktif");
        if (
            "OWNER".equals(roleCode) &&
            !Arrays.asList("OWNER", "SUPER_ADMIN").contains(roles.get(0))
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Penugasan Owner memerlukan akun dengan role Owner"
        );
        db.update(
            "INSERT INTO event_assignments(event_id,user_id,role_code) VALUES(?,?,?) ON CONFLICT(event_id,user_id,role_code) WHERE category_id IS NULL AND is_active=true DO NOTHING",
            eventId,
            userId,
            roleCode
        );
    }
}
