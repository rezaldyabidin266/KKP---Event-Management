package com.skyline.skatecross.modules.registration.service;

import com.skyline.skatecross.common.security.AccessService;
import com.skyline.skatecross.modules.billing.service.BillingService;
import com.skyline.skatecross.modules.registration.dto.*;
import com.skyline.skatecross.modules.registration.repository.RegistrationStore;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationService {

    private final JdbcTemplate db;
    private final AccessService access;
    private final BillingService billing;
    private final RegistrationStore store;
    private final Clock clock;

    public RegistrationService(
        JdbcTemplate db,
        AccessService access,
        BillingService billing,
        RegistrationStore store,
        Clock clock
    ) {
        this.db = db;
        this.access = access;
        this.billing = billing;
        this.store = store;
        this.clock = clock;
    }

    @Transactional
    public RegistrationResponse create(RegistrationRequest request) {
        long userId = access.current().getId();
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Map<String, Object>> events = db.queryForList(
            "SELECT * FROM events WHERE id=? FOR UPDATE",
            request.eventId
        );
        if (events.isEmpty()) fail("Event tidak ditemukan");
        Map<String, Object> event = events.get(0);
        OffsetDateTime opens = ((java.sql.Timestamp) event.get("registration_open_at"))
            .toInstant()
            .atOffset(now.getOffset());
        OffsetDateTime closes = ((java.sql.Timestamp) event.get("registration_close_at"))
            .toInstant()
            .atOffset(now.getOffset());
        if (
            !"PUBLISHED".equals(event.get("status")) || now.isBefore(opens) || !now.isBefore(closes)
        ) fail("Pendaftaran event belum dibuka atau sudah ditutup");
        LocalDate eventDate = ((java.sql.Date) event.get("event_date")).toLocalDate();
        Long picId = db.queryForObject(
            "INSERT INTO participant_pics(user_id,full_name,phone,email,club_name) VALUES(?,?,?,?,?) ON CONFLICT(user_id) WHERE user_id IS NOT NULL DO UPDATE SET full_name=EXCLUDED.full_name,phone=EXCLUDED.phone,email=EXCLUDED.email,club_name=EXCLUDED.club_name RETURNING id",
            Long.class,
            userId,
            request.picName.trim(),
            request.phone.trim(),
            request.email,
            request.clubName
        );
        long number = ((Number) event.get("next_registration_no")).longValue();
        db.update(
            "UPDATE events SET next_registration_no=next_registration_no+1 WHERE id=?",
            request.eventId
        );
        Long id = db.queryForObject(
            "INSERT INTO registrations(event_id,pic_id,registration_number,registration_code,registration_type) VALUES(?,?,?,?,?) RETURNING id",
            Long.class,
            request.eventId,
            picId,
            number,
            "REG-" + UUID.randomUUID().toString(),
            request.athletes.size() > 1 ? "TEAM" : "INDIVIDUAL"
        );
        Set<Long> athleteIds = new HashSet<>();
        for (RegistrationRequest.AthleteInput a : request.athletes) {
            long athleteId;
            if (a.id == null) {
                athleteId = db.queryForObject(
                    "INSERT INTO athletes(full_name,birth_date,gender,club_name) VALUES(?,?,?,?) RETURNING id",
                    Long.class,
                    a.fullName.trim(),
                    a.birthDate,
                    a.gender,
                    request.clubName
                );
            } else {
                List<Map<String, Object>> owned = db.queryForList(
                    "SELECT DISTINCT a.* FROM athletes a JOIN registration_athletes ra ON ra.athlete_id=a.id JOIN registrations r ON r.id=ra.registration_id JOIN participant_pics p ON p.id=r.pic_id WHERE a.id=? AND p.user_id=?",
                    a.id,
                    userId
                );
                if (owned.isEmpty()) fail("Atlet bukan milik pendaftaran Anda");
                Map<String, Object> saved = owned.get(0);
                athleteId = a.id;
                a.birthDate = ((java.sql.Date) saved.get("birth_date")).toLocalDate();
                a.gender = (String) saved.get("gender");
            }
            if (!athleteIds.add(athleteId)) fail(
                "Atlet yang sama tidak boleh diulang dalam satu pendaftaran"
            );
            db.update(
                "INSERT INTO registration_athletes(registration_id,athlete_id) VALUES(?,?)",
                id,
                athleteId
            );
            Set<Long> unique = new HashSet<>(a.categoryIds);
            if (unique.size() != a.categoryIds.size()) fail("Kategori atlet tidak boleh berulang");
            for (Long categoryId : new TreeSet<>(unique)) {
                List<Map<String, Object>> cats = db.queryForList(
                    "SELECT * FROM categories WHERE id=? AND event_id=? AND is_active=true FOR UPDATE",
                    categoryId,
                    request.eventId
                );
                if (cats.isEmpty()) fail("Kategori tidak tersedia pada event ini");
                Map<String, Object> c = cats.get(0);
                int age = Period.between(a.birthDate, eventDate).getYears();
                if (
                    age < ((Number) c.get("min_age")).intValue() ||
                    age > ((Number) c.get("max_age")).intValue()
                ) fail("Usia atlet tidak sesuai kategori " + c.get("name"));
                if (!"MIXED".equals(c.get("gender")) && !a.gender.equals(c.get("gender"))) fail(
                    "Jenis kelamin atlet tidak sesuai kategori " + c.get("name")
                );
                if (
                    c.get("registration_open_at") != null &&
                    now
                        .toInstant()
                        .isBefore(((java.sql.Timestamp) c.get("registration_open_at")).toInstant())
                ) fail("Pendaftaran kategori belum dibuka");
                if (
                    c.get("registration_close_at") != null &&
                    !now
                        .toInstant()
                        .isBefore(((java.sql.Timestamp) c.get("registration_close_at")).toInstant())
                ) fail("Pendaftaran kategori sudah ditutup");
                Integer count = db.queryForObject(
                    "SELECT count(*) FROM category_entries ce JOIN registrations r ON r.id=ce.registration_id WHERE ce.category_id=? AND r.status NOT IN ('CANCELLED','EXPIRED') AND ce.entry_status NOT IN ('WITHDRAWN','DISQUALIFIED')",
                    Integer.class,
                    categoryId
                );
                if (count >= ((Number) c.get("quota")).intValue()) fail(
                    "Kuota kategori " + c.get("name") + " telah penuh"
                );
                db.update(
                    "INSERT INTO category_entries(registration_id,event_id,athlete_id,category_id,registration_order,fee_snapshot) VALUES(?,?,?,?,?,?)",
                    id,
                    request.eventId,
                    athleteId,
                    categoryId,
                    number,
                    c.get("fee")
                );
            }
        }
        billing.issue(id, request.eventId, request.discountCode);
        return store.get(id);
    }

    public RegistrationResponse get(long id) {
        access.registration(id);
        return store.get(id);
    }

    public List<RegistrationResponse> mine() {
        return store
            .ownIds(access.current().getId())
            .stream()
            .map(store::get)
            .collect(Collectors.toList());
    }

    public List<RegistrationResponse> event(long id) {
        access.event(id, "REGISTRATION_MANAGEMENT", "VIEW");
        return store.eventIds(id).stream().map(store::get).collect(Collectors.toList());
    }

    private void fail(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
