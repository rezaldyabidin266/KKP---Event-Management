package com.skyline.skatecross.modules.registration.repository;

import com.skyline.skatecross.modules.registration.dto.RegistrationResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class RegistrationStore {

    private final JdbcTemplate db;

    public RegistrationStore(JdbcTemplate db) {
        this.db = db;
    }

    public RegistrationResponse get(long id) {
        List<RegistrationResponse> rows = db.query(
            "SELECT r.id,r.event_id,r.registration_code,r.status,e.name event_name,e.event_date,p.full_name pic_name,i.id invoice_id,i.status invoice_status,i.subtotal_amount,i.discount_amount,i.total_amount,EXISTS(SELECT 1 FROM opening_checkins c WHERE c.registration_id=r.id) checked_in FROM registrations r JOIN events e ON e.id=r.event_id JOIN participant_pics p ON p.id=r.pic_id JOIN invoices i ON i.registration_id=r.id WHERE r.id=?",
            (rs, n) -> {
                RegistrationResponse v = new RegistrationResponse();
                v.id = rs.getLong("id");
                v.eventId = rs.getLong("event_id");
                v.registrationCode = rs.getString("registration_code");
                v.status = rs.getString("status");
                v.eventName = rs.getString("event_name");
                v.eventDate = rs.getDate("event_date").toLocalDate();
                v.picName = rs.getString("pic_name");
                v.invoiceId = rs.getLong("invoice_id");
                v.invoiceStatus = rs.getString("invoice_status");
                v.subtotalAmount = rs.getBigDecimal("subtotal_amount");
                v.discountAmount = rs.getBigDecimal("discount_amount");
                v.totalAmount = rs.getBigDecimal("total_amount");
                v.checkedIn = rs.getBoolean("checked_in");
                return v;
            },
            id
        );
        if (rows.isEmpty()) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Pendaftaran tidak ditemukan"
        );
        RegistrationResponse v = rows.get(0);
        v.entries = db.query(
            "SELECT a.id athlete_id,a.full_name,a.birth_date,a.gender,c.id category_id,c.name category_name,ce.fee_snapshot FROM category_entries ce JOIN athletes a ON a.id=ce.athlete_id JOIN categories c ON c.id=ce.category_id WHERE ce.registration_id=? ORDER BY a.id,c.id",
            (rs, n) -> {
                RegistrationResponse.Entry e = new RegistrationResponse.Entry();
                e.athleteId = rs.getLong("athlete_id");
                e.fullName = rs.getString("full_name");
                e.birthDate = rs.getDate("birth_date").toLocalDate();
                e.gender = rs.getString("gender");
                e.categoryId = rs.getLong("category_id");
                e.categoryName = rs.getString("category_name");
                e.fee = rs.getBigDecimal("fee_snapshot");
                return e;
            },
            id
        );
        return v;
    }

    public List<Long> ownIds(long userId) {
        return db.queryForList(
            "SELECT r.id FROM registrations r JOIN participant_pics p ON p.id=r.pic_id WHERE p.user_id=? ORDER BY r.id DESC LIMIT 200",
            Long.class,
            userId
        );
    }

    public List<Long> eventIds(long eventId) {
        return db.queryForList(
            "SELECT id FROM registrations WHERE event_id=? ORDER BY id DESC LIMIT 500",
            Long.class,
            eventId
        );
    }
}
