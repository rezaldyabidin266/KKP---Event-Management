package com.skyline.skatecross.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.skyline.skatecross.modules.payment.service.MidtransClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.client.RestTemplate;

@SpringBootTest(
    properties = {
        "app.jwt.secret-base64=dGVzdC1vbmx5LXNlY3JldC1rZXktZm9yLWludGVncmF0aW9uLXRlc3RzLTMyaHBoYQ==",
        "app.midtrans.server-key=test-server-key",
        "app.midtrans.signature-secret-key=test-signature-secret",
        "app.bootstrap.email=admin@integration.test",
        "app.bootstrap.password=Integration-admin-123!",
    }
)
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(
    named = "KKP_TEST_DATABASE_URL",
    matches = "jdbc:postgresql://127\\.0\\.0\\.1:55439/skatecross_test"
)
class CoreFlowTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> System.getenv("KKP_TEST_DATABASE_URL"));
        r.add("spring.datasource.username", () -> "kkp_test");
        r.add("spring.datasource.password", () -> "");
    }

    @TestConfiguration
    static class Time {

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-12-18T05:00:00Z"), ZoneId.of("Asia/Jakarta"));
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    JdbcTemplate db;

    @Autowired
    MidtransClient midtrans;

    private JsonNode send(
        MockHttpServletRequestBuilder request,
        String auth,
        Object body,
        int expected
    ) throws Exception {
        if (auth != null) request.header("Authorization", "Bearer " + auth);
        if (body != null) request
            .contentType(MediaType.APPLICATION_JSON)
            .content(body instanceof String ? (String) body : json.writeValueAsString(body));
        org.springframework.mock.web.MockHttpServletResponse response = mvc
            .perform(request)
            .andReturn()
            .getResponse();
        assertEquals(expected, response.getStatus(), response.getContentAsString());
        return response.getContentAsString().isEmpty()
            ? json.createObjectNode()
            : json.readTree(response.getContentAsString());
    }

    private Map<String, Object> map(Object... pairs) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], pairs[i + 1]);
        return out;
    }

    private String login(String email, String password) throws Exception {
        return send(post("/api/auth/login"), null, map("email", email, "password", password), 200)
            .path("accessToken")
            .asText();
    }

    private Object registration(long eventId, long categoryId, String name, String discount) {
        return map(
            "eventId",
            eventId,
            "picName",
            "PIC Test",
            "phone",
            "08123456789",
            "email",
            "pic@integration.test",
            "discountCode",
            discount,
            "athletes",
            Collections.singletonList(
                map(
                    "fullName",
                    name,
                    "birthDate",
                    "2015-01-01",
                    "gender",
                    "MALE",
                    "categoryIds",
                    Collections.singletonList(categoryId)
                )
            )
        );
    }

    private String signature(JsonNode notification) throws Exception {
        String raw =
            notification.path("order_id").asText() +
            notification.path("status_code").asText() +
            notification.path("gross_amount").asText() +
            "test-signature-secret";
        StringBuilder out = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-512").digest(
            raw.getBytes(StandardCharsets.UTF_8)
        ))
            out.append(String.format("%02x", b));
        return out.toString();
    }

    @Test
    void fullWorkflowWithAuthorizationQuotaVerifiedPaymentAndIdempotentCheckIn() throws Exception {
        String admin = login("admin@integration.test", "Integration-admin-123!");
        long uid = send(get("/api/auth/me"), admin, null, 200).path("id").asLong();
        String suffix = UUID.randomUUID().toString();
        String picEmail = "pic-" + suffix + "@integration.test",
            otherEmail = "other-" + suffix + "@integration.test";
        for (String email : Arrays.asList(picEmail, otherEmail))
            send(
                post("/api/auth/signup"),
                null,
                map(
                    "fullName",
                    "Peserta Test",
                    "email",
                    email,
                    "password",
                    "Participant-test-123!"
                ),
                201
            );
        String participant = login(picEmail, "Participant-test-123!");
        String other = login(otherEmail, "Participant-test-123!");
        JsonNode event = send(
            post("/api/v1/events"),
            admin,
            map(
                "name",
                "Integration Event",
                "picUserId",
                uid,
                "eventDate",
                "2026-12-18",
                "registrationOpenAt",
                "2026-12-17T00:00:00+07:00",
                "registrationCloseAt",
                "2026-12-18T23:59:00+07:00",
                "categories",
                Collections.singletonList(
                    map(
                        "name",
                        "Putra U12",
                        "minAge",
                        0,
                        "maxAge",
                        12,
                        "gender",
                        "Putra",
                        "fee",
                        100000,
                        "quota",
                        2,
                        "cupSize",
                        4,
                        "preRaceWindowMinutes",
                        15,
                        "pjUserId",
                        uid
                    )
                )
            ),
            201
        );
        long eventId = event.path("id").asLong(),
            categoryId = event.path("categories").get(0).path("id").asLong();
        Long ownerRole = db.queryForObject("SELECT id FROM roles WHERE code='OWNER'", Long.class);
        String ownerEmail = "owner-" + suffix + "@integration.test";
        JsonNode ownerUser = send(
            post("/api/users"),
            admin,
            map(
                "roleId",
                ownerRole,
                "fullName",
                "Owner Integration",
                "email",
                ownerEmail,
                "password",
                "Owner-integration-123!"
            ),
            201
        );
        String owner = login(ownerEmail, "Owner-integration-123!");
        send(get("/api/v1/events/" + eventId), owner, null, 403);
        send(
            post("/api/v1/events/" + eventId + "/assignments"),
            admin,
            map("userId", ownerUser.path("id").asLong(), "roleCode", "OWNER"),
            201
        );
        send(get("/api/v1/events/" + eventId), owner, null, 200);
        send(post("/api/v1/events"), participant, map("name", "Forbidden"), 400);
        send(
            patch("/api/v1/events/" + eventId + "/status"),
            admin,
            map("status", "PUBLISHED"),
            200
        );
        send(post("/api/v1/events/" + eventId + "/rundown"), participant, null, 403);
        JsonNode rundown = send(post("/api/v1/events/" + eventId + "/rundown"), admin, null, 200);
        long rid = rundown.path("id").asLong();
        send(
            post("/api/v1/rundowns/" + rid + "/items"),
            admin,
            map(
                "title",
                "Registrasi ulang",
                "sequenceNo",
                1,
                "phase",
                "OPENING",
                "startsAt",
                "2026-12-18T07:00:00+07:00",
                "endsAt",
                "2026-12-18T08:00:00+07:00",
                "area",
                "Area A",
                "assignedStaffId",
                uid
            ),
            201
        );
        send(
            post("/api/v1/rundowns/" + rid + "/submit"),
            admin,
            map("submittedByUserId", 999999),
            200
        );
        send(
            post("/api/v1/rundowns/" + rid + "/reviews"),
            owner,
            map("decision", "APPROVED", "reviewedByUserId", 999999),
            200
        );
        assertEquals(
            ownerUser.path("id").asLong(),
            db.queryForObject(
                "SELECT reviewed_by_user_id FROM rundown_reviews WHERE rundown_id=?",
                Long.class,
                rid
            )
        );
        send(
            post("/api/v1/events/" + eventId + "/discounts"),
            admin,
            map(
                "code",
                "TEST10",
                "name",
                "Test configured discount",
                "discountType",
                "PERCENT",
                "value",
                10,
                "startsAt",
                "2026-12-17T00:00:00+07:00",
                "endsAt",
                "2026-12-19T00:00:00+07:00"
            ),
            201
        );
        JsonNode registration = send(
            post("/api/v1/registrations"),
            participant,
            registration(eventId, categoryId, "Atlet Satu", "TEST10"),
            201
        );
        long id = registration.path("id").asLong();
        assertEquals(90000, registration.path("totalAmount").asInt());
        assertEquals(10000, registration.path("discountAmount").asInt());
        send(get("/api/v1/registrations/" + id), other, null, 403);
        send(get("/api/v1/registrations/" + id + "/ticket"), participant, null, 409);
        send(
            post("/api/v1/registrations"),
            participant,
            registration(eventId, categoryId, "Atlet Dua", ""),
            201
        );
        send(
            post("/api/v1/registrations"),
            participant,
            registration(eventId, categoryId, "Atlet Tiga", ""),
            400
        );
        assertEquals(
            2,
            db.queryForObject(
                "SELECT count(*) FROM registrations WHERE event_id=?",
                Integer.class,
                eventId
            )
        );
        RestTemplate http = (RestTemplate) ReflectionTestUtils.getField(midtrans, "http");
        MockRestServiceServer remote = MockRestServiceServer.bindTo(http).build();
        remote
            .expect(requestTo("https://app.sandbox.midtrans.com/snap/v1/transactions"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.transaction_details.gross_amount").value(90000))
            .andRespond(
                withSuccess(
                    "{\"token\":\"test-token\",\"redirect_url\":\"https://app.sandbox.midtrans.com/snap/v2/test-token\"}",
                    MediaType.APPLICATION_JSON
                )
            );
        send(post("/api/v1/registrations/" + id + "/checkout"), participant, null, 200);
        remote.verify();
        remote.reset();
        send(post("/api/v1/registrations/" + id + "/checkout"), participant, null, 200);
        String order = db.queryForObject(
            "SELECT merchant_reference FROM payments WHERE invoice_id=?",
            String.class,
            registration.path("invoiceId").asLong()
        );
        ObjectNode verified = json
            .createObjectNode()
            .put("order_id", order)
            .put("transaction_status", "settlement")
            .put("transaction_id", "tx-test-" + order)
            .put("gross_amount", "90000.00")
            .put("currency", "IDR")
            .put("status_code", "200");
        ObjectNode notification = verified.deepCopy();
        notification.put("signature_key", "invalid");
        send(post("/api/v1/payments/midtrans/notification"), null, notification, 401);
        notification.put("signature_key", signature(notification));
        ObjectNode wrongAmount = verified.deepCopy().put("gross_amount", "1.00");
        remote
            .expect(requestTo("https://api.sandbox.midtrans.com/v2/" + order + "/status"))
            .andRespond(withSuccess(wrongAmount.toString(), MediaType.APPLICATION_JSON));
        send(post("/api/v1/payments/midtrans/notification"), null, notification, 409);
        remote.verify();
        remote.reset();
        assertEquals(
            "UNPAID",
            db.queryForObject(
                "SELECT status FROM invoices WHERE id=?",
                String.class,
                registration.path("invoiceId").asLong()
            )
        );
        for (int i = 0; i < 2; i++) {
            remote
                .expect(requestTo("https://api.sandbox.midtrans.com/v2/" + order + "/status"))
                .andRespond(withSuccess(verified.toString(), MediaType.APPLICATION_JSON));
            send(post("/api/v1/payments/midtrans/notification"), null, notification, 200);
            remote.verify();
            remote.reset();
        }
        assertEquals(
            1,
            db.queryForObject(
                "SELECT count(*) FROM payment_webhooks WHERE payment_id=(SELECT id FROM payments WHERE merchant_reference=?)",
                Integer.class,
                order
            )
        );
        JsonNode ticket = send(
            get("/api/v1/registrations/" + id + "/ticket"),
            participant,
            null,
            200
        );
        assertTrue(ticket.path("svg").asText().contains("<svg"));
        db.update("UPDATE events SET event_date='2026-12-19' WHERE id=?", eventId);
        send(
            post("/api/v1/events/" + eventId + "/check-ins"),
            admin,
            map("reference", ticket.path("token").asText(), "method", "QR"),
            400
        );
        db.update("UPDATE events SET event_date='2026-12-18' WHERE id=?", eventId);
        send(
            post("/api/v1/events/" + eventId + "/check-ins"),
            participant,
            map("reference", ticket.path("token").asText(), "method", "QR"),
            403
        );
        for (int i = 0; i < 2; i++) send(
            post("/api/v1/events/" + eventId + "/check-ins"),
            admin,
            map("reference", ticket.path("token").asText(), "method", "QR"),
            200
        );
        assertEquals(
            1,
            db.queryForObject(
                "SELECT count(*) FROM opening_checkins WHERE registration_id=?",
                Integer.class,
                id
            )
        );
        send(
            post("/api/v1/events/" + eventId + "/check-ins"),
            admin,
            map("reference", registration.path("registrationCode").asText(), "method", "MANUAL"),
            400
        );
    }
}
