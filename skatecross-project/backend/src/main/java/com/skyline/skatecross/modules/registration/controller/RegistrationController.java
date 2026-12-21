package com.skyline.skatecross.modules.registration.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.skyline.skatecross.modules.checkin.service.CheckInService;
import com.skyline.skatecross.modules.discount.service.DiscountService;
import com.skyline.skatecross.modules.payment.service.PaymentService;
import com.skyline.skatecross.modules.registration.dto.*;
import com.skyline.skatecross.modules.registration.service.RegistrationService;
import com.skyline.skatecross.modules.ticket.service.TicketService;
import java.util.*;
import javax.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RegistrationController {

    private final RegistrationService registrations;
    private final PaymentService payments;
    private final DiscountService discounts;
    private final TicketService tickets;
    private final CheckInService checkIns;

    public RegistrationController(
        RegistrationService registrations,
        PaymentService payments,
        DiscountService discounts,
        TicketService tickets,
        CheckInService checkIns
    ) {
        this.registrations = registrations;
        this.payments = payments;
        this.discounts = discounts;
        this.tickets = tickets;
        this.checkIns = checkIns;
    }

    @PostMapping("/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse create(@Valid @RequestBody RegistrationRequest r) {
        return registrations.create(r);
    }

    @GetMapping("/registrations")
    public List<RegistrationResponse> mine() {
        return registrations.mine();
    }

    @GetMapping("/registrations/{id}")
    public RegistrationResponse get(@PathVariable long id) {
        return registrations.get(id);
    }

    @GetMapping("/events/{eventId}/registrations")
    public List<RegistrationResponse> event(@PathVariable long eventId) {
        return registrations.event(eventId);
    }

    @PostMapping("/registrations/{id}/checkout")
    public PaymentService.Checkout checkout(@PathVariable long id) {
        return payments.checkout(id);
    }

    @PostMapping("/registrations/{id}/payment-status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refresh(@PathVariable long id) {
        payments.refresh(id);
    }

    @GetMapping("/registrations/{id}/ticket")
    public Map<String, String> ticket(@PathVariable long id) {
        return tickets.get(id);
    }

    @PostMapping("/events/{eventId}/check-ins")
    public Map<String, Object> checkIn(
        @PathVariable long eventId,
        @Valid @RequestBody CheckInService.Request request
    ) {
        return checkIns.checkIn(eventId, request);
    }

    @GetMapping("/events/{eventId}/discounts")
    public List<Map<String, Object>> discounts(@PathVariable long eventId) {
        return discounts.list(eventId);
    }

    @PostMapping("/events/{eventId}/discounts")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createDiscount(
        @PathVariable long eventId,
        @Valid @RequestBody DiscountService.Request request
    ) {
        return discounts.create(eventId, request);
    }

    @PostMapping("/payments/midtrans/notification")
    public Map<String, String> notification(@RequestBody JsonNode body) {
        payments.notification(body);
        return Collections.singletonMap("status", "ok");
    }
}
