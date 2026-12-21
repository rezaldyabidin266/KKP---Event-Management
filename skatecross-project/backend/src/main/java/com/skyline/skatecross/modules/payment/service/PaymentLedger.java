package com.skyline.skatecross.modules.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.skyline.skatecross.modules.ticket.service.TicketService;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentLedger {

    private final JdbcTemplate db;
    private final TicketService tickets;

    public PaymentLedger(JdbcTemplate db, TicketService tickets) {
        this.db = db;
        this.tickets = tickets;
    }

    @Transactional
    public Map<String, Object> reserve(long registrationId) {
        Map<String, Object> invoice = db.queryForMap(
            "SELECT i.*,r.status registration_status FROM invoices i JOIN registrations r ON r.id=i.registration_id WHERE i.registration_id=? FOR UPDATE OF i",
            registrationId
        );
        if (
            !"UNPAID".equals(invoice.get("status")) ||
            !"AWAITING_PAYMENT".equals(invoice.get("registration_status"))
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Tagihan tidak menunggu pembayaran"
        );
        List<Map<String, Object>> active = db.queryForList(
            "SELECT * FROM payments WHERE invoice_id=? AND status IN ('CREATED','PENDING') ORDER BY id DESC LIMIT 1",
            invoice.get("id")
        );
        if (!active.isEmpty()) return active.get(0);
        String order = "SC-" + UUID.randomUUID();
        Long id = db.queryForObject(
            "INSERT INTO payments(invoice_id,gateway,merchant_reference,amount,status,idempotency_key) VALUES(?,'MIDTRANS',?,?,'CREATED',?) RETURNING id",
            Long.class,
            invoice.get("id"),
            order,
            invoice.get("total_amount"),
            order
        );
        return db.queryForMap("SELECT * FROM payments WHERE id=?", id);
    }

    @Transactional
    public void saveCheckout(long paymentId, String url, String token) {
        if (
            url == null ||
            !url.matches("https://app(?:\\.sandbox)?\\.midtrans\\.com/.*") ||
            token == null
        ) throw new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Respons halaman pembayaran tidak valid"
        );
        db.update(
            "UPDATE payments SET payment_url=?,checkout_token=?,status='PENDING' WHERE id=? AND status='CREATED'",
            url,
            token,
            paymentId
        );
    }

    public Map<String, Object> latest(long registrationId) {
        List<Map<String, Object>> rows = db.queryForList(
            "SELECT p.* FROM payments p JOIN invoices i ON i.id=p.invoice_id WHERE i.registration_id=? ORDER BY p.id DESC LIMIT 1",
            registrationId
        );
        if (rows.isEmpty()) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Belum ada transaksi pembayaran"
        );
        return rows.get(0);
    }

    @Transactional
    public void apply(JsonNode verified, boolean notificationSignatureVerified) {
        String order = verified.path("order_id").asText();
        List<Map<String, Object>> rows = db.queryForList(
            "SELECT i.id invoice_id,i.registration_id,p.id payment_id,p.amount FROM payments p JOIN invoices i ON i.id=p.invoice_id WHERE p.merchant_reference=? AND p.gateway='MIDTRANS' FOR UPDATE OF i,p",
            order
        );
        if (rows.isEmpty()) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Transaksi tidak ditemukan"
        );
        Map<String, Object> p = rows.get(0);
        BigDecimal amount;
        try {
            amount = new BigDecimal(verified.path("gross_amount").asText());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Nilai transaksi Midtrans tidak valid"
            );
        }
        if (amount.compareTo((BigDecimal) p.get("amount")) != 0) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Nominal pembayaran tidak sesuai tagihan"
        );
        if (
            verified.has("currency") && !"IDR".equals(verified.path("currency").asText())
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Mata uang pembayaran tidak sesuai"
        );
        String provider = verified.path("transaction_status").asText();
        boolean paid = MidtransClient.paid(verified);
        String state = paid
            ? "SUCCEEDED"
            : "expire".equals(provider)
              ? "EXPIRED"
              : "cancel".equals(provider)
                ? "CANCELLED"
                : "deny".equals(provider) || "failure".equals(provider)
                  ? "FAILED"
                  : "PENDING";
        db.update(
            "UPDATE payments SET status=CASE WHEN status='SUCCEEDED' THEN status ELSE ? END,provider_status=?,paid_at=CASE WHEN ? THEN COALESCE(paid_at,now()) ELSE paid_at END,external_payment_id=COALESCE(?,external_payment_id) WHERE id=?",
            state,
            provider,
            paid,
            verified.path("transaction_id").asText(null),
            p.get("payment_id")
        );
        if (paid) {
            db.update(
                "UPDATE invoices SET status='PAID',paid_at=COALESCE(paid_at,now()) WHERE id=?",
                p.get("invoice_id")
            );
            db.update(
                "UPDATE registrations SET status='CONFIRMED' WHERE id=? AND status='AWAITING_PAYMENT'",
                p.get("registration_id")
            );
            db.update(
                "UPDATE category_entries SET entry_status='CONFIRMED' WHERE registration_id=?",
                p.get("registration_id")
            );
            tickets.issue(((Number) p.get("registration_id")).longValue());
        }
        String eventId = TicketService.hash(
            order + "|" + provider + "|" + verified.path("transaction_id").asText()
        );
        com.fasterxml.jackson.databind.node.ObjectNode safePayload = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        for (String field : Arrays.asList("order_id", "transaction_id", "transaction_status", "gross_amount", "currency", "status_code", "fraud_status", "settlement_time")) {
            if (verified.has(field)) safePayload.set(field, verified.get(field));
        }
        db.update(
            "INSERT INTO payment_webhooks(payment_id,gateway,external_event_id,signature_valid,process_status,payload,processed_at) VALUES(?,'MIDTRANS',?,?,'PROCESSED',?::jsonb,now()) ON CONFLICT(gateway,external_event_id) DO UPDATE SET signature_valid=payment_webhooks.signature_valid OR EXCLUDED.signature_valid",
            p.get("payment_id"),
            eventId,
            notificationSignatureVerified,
            safePayload.toString()
        );
    }
}
