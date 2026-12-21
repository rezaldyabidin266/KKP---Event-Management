package com.skyline.skatecross.modules.registration.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class RegistrationResponse {

    public Long id, eventId, invoiceId;
    public String registrationCode, status, eventName, picName, invoiceStatus;
    public LocalDate eventDate;
    public BigDecimal subtotalAmount, discountAmount, totalAmount;
    public boolean checkedIn;
    public List<Entry> entries;

    public static class Entry {

        public Long athleteId, categoryId;
        public String fullName, categoryName, gender;
        public LocalDate birthDate;
        public BigDecimal fee;
    }
}
