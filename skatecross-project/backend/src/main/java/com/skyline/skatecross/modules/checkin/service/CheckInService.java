package com.skyline.skatecross.modules.checkin.service;

import com.skyline.skatecross.common.security.AccessService;
import com.skyline.skatecross.modules.ticket.service.TicketService;
import java.time.*;
import java.util.*;
import javax.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CheckInService {

    public static class Request {

        @NotBlank
        public String reference;

        @NotBlank
        @Pattern(regexp = "QR|MANUAL")
        public String method;

        @Size(max = 1000)
        public String notes;
    }

    private final JdbcTemplate db;
    private final AccessService access;
    private final Clock clock;

    public CheckInService(JdbcTemplate db, AccessService access, Clock clock) {
        this.db = db;
        this.access = access;
        this.clock = clock;
    }

    @Transactional
    public Map<String, Object> checkIn(long eventId, Request request) {
        access.event(eventId, "REGISTRATION_MANAGEMENT", "EDIT");
        if (
            "MANUAL".equals(request.method) &&
            (request.notes == null || request.notes.trim().isEmpty())
        ) bad("Catatan verifikasi manual wajib diisi");
        List<Map<String, Object>> rows = db.queryForList(
            "SELECT r.id,r.status,i.status invoice_status,e.event_date,q.id qr_pass_id,q.token_hash,q.revoked_at FROM registrations r JOIN invoices i ON i.registration_id=r.id JOIN events e ON e.id=r.event_id LEFT JOIN qr_passes q ON q.registration_id=r.id WHERE r.event_id=? AND " +
                ("QR".equals(request.method) ? "q.token_hash=?" : "r.registration_code=?") +
                " FOR UPDATE OF r",
            eventId,
            "QR".equals(request.method)
                ? TicketService.hash(request.reference.trim())
                : request.reference.trim()
        );
        if (rows.isEmpty()) bad("Pendaftaran atau QR tidak ditemukan pada event ini");
        Map<String, Object> row = rows.get(0);
        if (
            !LocalDate.now(clock).equals(((java.sql.Date) row.get("event_date")).toLocalDate())
        ) bad("Check-in hanya dapat dilakukan pada hari pelaksanaan event");
        if (
            !"PAID".equals(row.get("invoice_status")) || !"CONFIRMED".equals(row.get("status"))
        ) bad("Pendaftaran belum lunas atau belum dikonfirmasi");
        if ("QR".equals(request.method) && row.get("revoked_at") != null) bad("QR telah dicabut");
        Long id = ((Number) row.get("id")).longValue();
        db.update(
            "INSERT INTO opening_checkins(registration_id,checked_in_by_user_id,qr_pass_id,method,manual_validation_note) VALUES(?,?,?,?,?) ON CONFLICT(registration_id) DO NOTHING",
            id,
            access.current().getId(),
            "QR".equals(request.method) ? row.get("qr_pass_id") : null,
            request.method,
            request.notes
        );
        return db.queryForMap(
            "SELECT id,registration_id,method,checked_in_at FROM opening_checkins WHERE registration_id=?",
            id
        );
    }

    private void bad(String m) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, m);
    }
}
