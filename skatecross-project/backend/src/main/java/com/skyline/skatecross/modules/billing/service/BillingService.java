package com.skyline.skatecross.modules.billing.service;

import com.skyline.skatecross.modules.discount.service.DiscountService;
import com.skyline.skatecross.modules.ticket.service.TicketService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingService {

    private final JdbcTemplate db;
    private final DiscountService discounts;
    private final TicketService tickets;

    public BillingService(JdbcTemplate db, DiscountService discounts, TicketService tickets) {
        this.db = db;
        this.discounts = discounts;
        this.tickets = tickets;
    }

    @Transactional
    public long issue(long registrationId, long eventId, String discountCode) {
        List<Map<String, Object>> entries = db.queryForList(
            "SELECT ce.id,ce.fee_snapshot,c.name FROM category_entries ce JOIN categories c ON c.id=ce.category_id WHERE ce.registration_id=?",
            registrationId
        );
        BigDecimal subtotal = entries
            .stream()
            .map(e -> (BigDecimal) e.get("fee_snapshot"))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        DiscountService.Deduction d = discounts.resolve(eventId, discountCode, subtotal);
        BigDecimal total = subtotal.subtract(d.amount);
        boolean free = total.signum() == 0;
        Long invoiceId = db.queryForObject(
            "INSERT INTO invoices(registration_id,invoice_code,subtotal_amount,discount_amount,discount_id,total_amount,status,paid_at) VALUES(?,?,?,?,?,?,?,CASE WHEN ? THEN now() ELSE NULL END) RETURNING id",
            Long.class,
            registrationId,
            "INV-" + UUID.randomUUID().toString(),
            subtotal,
            d.amount,
            d.id,
            total,
            free ? "PAID" : "UNPAID",
            free
        );
        for (Map<String, Object> e : entries)
            db.update(
                "INSERT INTO invoice_items(invoice_id,registration_id,category_entry_id,description,unit_price,quantity,line_amount) VALUES(?,?,?,?,?,1,?)",
                invoiceId,
                registrationId,
                e.get("id"),
                e.get("name"),
                e.get("fee_snapshot"),
                e.get("fee_snapshot")
            );
        if (free) {
            db.update("UPDATE registrations SET status='CONFIRMED' WHERE id=?", registrationId);
            db.update(
                "UPDATE category_entries SET entry_status='CONFIRMED' WHERE registration_id=?",
                registrationId
            );
            tickets.issue(registrationId);
        }
        return invoiceId;
    }
}
