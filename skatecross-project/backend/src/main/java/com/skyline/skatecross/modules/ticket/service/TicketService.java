package com.skyline.skatecross.modules.ticket.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.skyline.skatecross.common.security.AccessService;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {

    private final JdbcTemplate db;
    private final AccessService access;
    private final byte[] key;

    public TicketService(
        JdbcTemplate db,
        AccessService access,
        @Value("${app.jwt.secret-base64}") String secret
    ) {
        this.db = db;
        this.access = access;
        this.key = Base64.getDecoder().decode(secret);
    }

    private String token(long registrationId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return (
                "SC1." +
                registrationId +
                "." +
                Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(
                        mac.doFinal(
                            ("event-checkin:v1:" + registrationId).getBytes(StandardCharsets.UTF_8)
                        )
                    )
            );
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Gagal membuat tiket", e);
        }
    }

    public static String hash(String raw) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(
                raw.getBytes(StandardCharsets.UTF_8)
            );
            StringBuilder s = new StringBuilder();
            for (byte b : bytes) s.append(String.format("%02x", b));
            return s.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public void issue(long registrationId) {
        db.update(
            "INSERT INTO qr_passes(registration_id,token_hash) VALUES(?,?) ON CONFLICT(registration_id) DO NOTHING",
            registrationId,
            hash(token(registrationId))
        );
    }

    public Map<String, String> get(long registrationId) {
        access.registration(registrationId);
        String raw = token(registrationId);
        Integer count = db.queryForObject(
            "SELECT count(*) FROM qr_passes q JOIN invoices i ON i.registration_id=q.registration_id WHERE q.registration_id=? AND q.token_hash=? AND q.revoked_at IS NULL AND i.status='PAID'",
            Integer.class,
            registrationId,
            hash(raw)
        );
        if (count == 0) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Tiket tersedia setelah tagihan lunas"
        );
        try {
            BitMatrix matrix = new QRCodeWriter().encode(raw, BarcodeFormat.QR_CODE, 240, 240);
            StringBuilder svg = new StringBuilder(
                "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 240 240'><rect width='240' height='240' fill='white'/><path fill='black' d='"
            );
            for (int y = 0; y < 240; y++) for (int x = 0; x < 240; x++) if (
                matrix.get(x, y)
            ) svg.append("M").append(x).append(" ").append(y).append("h1v1h-1z");
            svg.append("'/></svg>");
            Map<String, String> out = new LinkedHashMap<>();
            out.put("token", raw);
            out.put("svg", svg.toString());
            return out;
        } catch (com.google.zxing.WriterException e) {
            throw new IllegalStateException("Gagal membuat QR", e);
        }
    }
}
