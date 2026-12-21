package com.skyline.skatecross.modules.payment;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skyline.skatecross.modules.payment.service.MidtransClient;
import org.junit.jupiter.api.Test;

class MidtransStatusTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void captureRequiresAcceptedFraudStatus() {
        assertFalse(
            MidtransClient.paid(json.createObjectNode().put("transaction_status", "capture"))
        );
        assertFalse(
            MidtransClient.paid(
                json
                    .createObjectNode()
                    .put("transaction_status", "capture")
                    .put("fraud_status", "challenge")
            )
        );
        assertTrue(
            MidtransClient.paid(
                json
                    .createObjectNode()
                    .put("transaction_status", "capture")
                    .put("fraud_status", "accept")
            )
        );
    }

    @Test
    void pendingCannotIssuePaidTicket() {
        assertFalse(
            MidtransClient.paid(json.createObjectNode().put("transaction_status", "pending"))
        );
    }
}
