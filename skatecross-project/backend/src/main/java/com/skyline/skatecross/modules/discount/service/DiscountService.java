package com.skyline.skatecross.modules.discount.service;

import com.skyline.skatecross.common.security.AccessService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.*;
import javax.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DiscountService {

    public static class Request {

        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9_-]{1,40}")
        public String code;

        @NotBlank
        @Size(max = 160)
        public String name;

        @NotBlank
        @Pattern(regexp = "FIXED|PERCENT")
        public String discountType;

        @NotNull
        @DecimalMin("0.01")
        public BigDecimal value;

        @NotNull
        public OffsetDateTime startsAt, endsAt;
    }

    public static class Deduction {

        public Long id;
        public BigDecimal amount = BigDecimal.ZERO.setScale(2);
    }

    private final JdbcTemplate db;
    private final AccessService access;
    private final Clock clock;

    public DiscountService(JdbcTemplate db, AccessService access, Clock clock) {
        this.db = db;
        this.access = access;
        this.clock = clock;
    }

    public static BigDecimal calculate(BigDecimal subtotal, String type, BigDecimal value) {
        if (
            subtotal.signum() < 0 ||
            value.signum() <= 0 ||
            (!"FIXED".equals(type) && !"PERCENT".equals(type)) ||
            ("PERCENT".equals(type) && value.compareTo(new BigDecimal("100")) > 0)
        ) throw new IllegalArgumentException("Nilai diskon tidak valid");
        return (
            "PERCENT".equals(type)
                ? subtotal.multiply(value).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
                : value
        )
            .min(subtotal)
            .setScale(2, RoundingMode.HALF_UP);
    }

    public Deduction resolve(long eventId, String code, BigDecimal subtotal) {
        Deduction out = new Deduction();
        if (code == null || code.trim().isEmpty()) return out;
        List<Map<String, Object>> rows = db.queryForList(
            "SELECT id,discount_type,value FROM discounts WHERE event_id=? AND code=? AND is_active=true AND starts_at<=? AND ends_at>?",
            eventId,
            code.trim().toUpperCase(Locale.ROOT),
            OffsetDateTime.now(clock),
            OffsetDateTime.now(clock)
        );
        if (rows.isEmpty()) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Kode diskon tidak berlaku untuk event ini"
        );
        Map<String, Object> d = rows.get(0);
        out.id = ((Number) d.get("id")).longValue();
        out.amount = calculate(
            subtotal,
            (String) d.get("discount_type"),
            (BigDecimal) d.get("value")
        );
        return out;
    }

    @Transactional
    public Map<String, Object> create(long eventId, Request r) {
        access.event(eventId, "EVENT_MANAGEMENT", "EDIT");
        if (!r.endsAt.isAfter(r.startsAt)) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Akhir periode diskon harus setelah awal periode"
        );
        calculate(BigDecimal.ONE, r.discountType, r.value);
        Long id = db.queryForObject(
            "INSERT INTO discounts(event_id,code,name,discount_type,value,starts_at,ends_at) VALUES(?,?,?,?,?,?,?) RETURNING id",
            Long.class,
            eventId,
            r.code.trim().toUpperCase(Locale.ROOT),
            r.name.trim(),
            r.discountType,
            r.value,
            r.startsAt,
            r.endsAt
        );
        return db.queryForMap("SELECT * FROM discounts WHERE id=?", id);
    }

    public List<Map<String, Object>> list(long eventId) {
        access.event(eventId, "EVENT_MANAGEMENT", "VIEW");
        return db.queryForList(
            "SELECT * FROM discounts WHERE event_id=? ORDER BY id DESC",
            eventId
        );
    }
}
