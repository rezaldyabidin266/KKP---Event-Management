package com.skyline.skatecross.modules.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Component
public class MidtransClient {

    private final RestTemplate http;
    private final ObjectMapper json;
    private final String serverKey, signatureSecret, snapBase, apiBase;

    public MidtransClient(
        RestTemplateBuilder builder,
        ObjectMapper json,
        @Value("${app.midtrans.server-key:}") String key,
        @Value("${app.midtrans.signature-secret-key:}") String signatureSecret,
        @Value("${app.midtrans.production:false}") boolean production
    ) {
        this.http = builder
            .setConnectTimeout(Duration.ofSeconds(5))
            .setReadTimeout(Duration.ofSeconds(15))
            .build();
        this.json = json;
        this.serverKey = key;
        this.signatureSecret = signatureSecret;
        snapBase = production ? "https://app.midtrans.com" : "https://app.sandbox.midtrans.com";
        apiBase = production ? "https://api.midtrans.com" : "https://api.sandbox.midtrans.com";
    }

    private HttpHeaders headers() {
        if (serverKey.isEmpty()) throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Midtrans belum dikonfigurasi oleh pengelola"
        );
        HttpHeaders h = new HttpHeaders();
        h.setBasicAuth(serverKey, "");
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    public JsonNode checkout(String orderId, BigDecimal total) {
        Map<String, Object> transaction = new LinkedHashMap<>();
        transaction.put("order_id", orderId);
        transaction.put("gross_amount", total);
        try {
            return http
                .exchange(
                    snapBase + "/snap/v1/transactions",
                    HttpMethod.POST,
                    new HttpEntity<>(
                        Collections.singletonMap("transaction_details", transaction),
                        headers()
                    ),
                    JsonNode.class
                )
                .getBody();
        } catch (RestClientException e) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Midtrans belum memberikan halaman pembayaran; coba periksa status transaksi"
            );
        }
    }

    public JsonNode status(String orderId) {
        if (!orderId.matches("SC-[a-f0-9-]{36}")) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Referensi transaksi tidak valid"
        );
        try {
            return http
                .exchange(
                    apiBase + "/v2/" + orderId + "/status",
                    HttpMethod.GET,
                    new HttpEntity<>(headers()),
                    JsonNode.class
                )
                .getBody();
        } catch (RestClientException e) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Status Midtrans belum dapat diperiksa"
            );
        }
    }

    public void verifySignature(JsonNode body) {
        if (signatureSecret.isEmpty()) throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Kunci verifikasi notifikasi Midtrans belum dikonfigurasi"
        );
        String raw =
            body.path("order_id").asText() +
            body.path("status_code").asText() +
            body.path("gross_amount").asText() +
            signatureSecret;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-512").digest(
                raw.getBytes(StandardCharsets.UTF_8)
            );
            StringBuilder expected = new StringBuilder();
            for (byte b : hash) expected.append(String.format("%02x", b));
            if (
                !MessageDigest.isEqual(
                    expected.toString().getBytes(StandardCharsets.US_ASCII),
                    body.path("signature_key").asText().getBytes(StandardCharsets.US_ASCII)
                )
            ) throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Signature notifikasi tidak valid"
            );
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean paid(JsonNode status) {
        String state = status.path("transaction_status").asText();
        return (
            "settlement".equals(state) ||
            ("capture".equals(state) && "accept".equals(status.path("fraud_status").asText()))
        );
    }
}
