package com.skyline.skatecross.common.security;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccessService {

    private final JdbcTemplate db;

    public AccessService(JdbcTemplate db) {
        this.db = db;
    }

    public AuthenticatedUser current() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (
            a == null || !(a.getPrincipal() instanceof AuthenticatedUser)
        ) throw new ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "Silakan masuk terlebih dahulu"
        );
        return (AuthenticatedUser) a.getPrincipal();
    }

    public boolean admin() {
        return "SUPER_ADMIN".equals(current().getRoleCode());
    }

    public void page(String key, String action) {
        if (admin()) return;
        String column;
        switch (action) {
            case "CREATE":
                column = "can_create";
                break;
            case "EDIT":
                column = "can_edit";
                break;
            case "APPROVE":
                column = "can_approve";
                break;
            default:
                column = "can_view";
        }
        Integer count = db.queryForObject(
            "SELECT count(*) FROM users u JOIN role_access a ON a.role_id=u.role_id WHERE u.id=? AND a.page_key=? AND a." +
                column,
            Integer.class,
            current().getId(),
            key
        );
        if (count == null || count == 0) denied();
    }

    public void event(long eventId, String key, String action) {
        page(key, action);
        if (admin()) return;
        Integer count = db.queryForObject(
            "SELECT count(*) FROM event_assignments WHERE event_id=? AND user_id=? AND category_id IS NULL AND is_active=true" +
                ("APPROVE".equals(action) ? " AND role_code IN ('OWNER','EVENT_CHAIR')" : ""),
            Integer.class,
            eventId,
            current().getId()
        );
        if (count == null || count == 0) denied();
    }

    public void registration(long id) {
        java.util.List<java.util.Map<String, Object>> rows = db.queryForList(
            "SELECT r.event_id,p.user_id FROM registrations r JOIN participant_pics p ON p.id=r.pic_id WHERE r.id=?",
            id
        );
        if (rows.isEmpty()) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Pendaftaran tidak ditemukan"
        );
        java.util.Map<String, Object> row = rows.get(0);
        if (current().getId().equals(row.get("user_id"))) return;
        event(((Number) row.get("event_id")).longValue(), "REGISTRATION_MANAGEMENT", "VIEW");
    }

    private void denied() {
        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Anda tidak memiliki kewenangan untuk tindakan ini"
        );
    }
}
