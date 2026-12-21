package com.skyline.skatecross.modules.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.skyline.skatecross.common.security.AccessService;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    public static class Checkout {

        public String orderId, paymentUrl, status;
        public BigDecimal amount;
    }

    private final PaymentLedger ledger;
    private final MidtransClient midtrans;
    private final AccessService access;

    public PaymentService(PaymentLedger ledger, MidtransClient midtrans, AccessService access) {
        this.ledger = ledger;
        this.midtrans = midtrans;
        this.access = access;
    }

    public Checkout checkout(long registrationId) {
        access.registration(registrationId);
        Map<String, Object> p = ledger.reserve(registrationId);
        String url = (String) p.get("payment_url");
        if (url == null) {
            JsonNode response = midtrans.checkout(
                (String) p.get("merchant_reference"),
                (BigDecimal) p.get("amount")
            );
            url = response.path("redirect_url").asText(null);
            ledger.saveCheckout(
                ((Number) p.get("id")).longValue(),
                url,
                response.path("token").asText(null)
            );
        }
        Checkout out = new Checkout();
        out.orderId = (String) p.get("merchant_reference");
        out.paymentUrl = url;
        out.amount = (BigDecimal) p.get("amount");
        out.status = "PENDING";
        return out;
    }

    public void refresh(long registrationId) {
        access.registration(registrationId);
        Map<String, Object> p = ledger.latest(registrationId);
        ledger.apply(midtrans.status((String) p.get("merchant_reference")), false);
    }

    public void notification(JsonNode body) {
        midtrans.verifySignature(body);
        ledger.apply(midtrans.status(body.path("order_id").asText()), true);
    }
}
