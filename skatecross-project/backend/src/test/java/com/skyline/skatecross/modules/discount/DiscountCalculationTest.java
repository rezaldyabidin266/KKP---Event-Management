package com.skyline.skatecross.modules.discount;

import static org.junit.jupiter.api.Assertions.*;

import com.skyline.skatecross.modules.discount.service.DiscountService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DiscountCalculationTest {

    @Test
    void calculatesPercentageAndRoundsCurrency() {
        assertEquals(
            new BigDecimal("1234.57"),
            DiscountService.calculate(new BigDecimal("12345.67"), "PERCENT", new BigDecimal("10"))
        );
    }

    @Test
    void capsFixedDiscountAtSubtotal() {
        assertEquals(
            new BigDecimal("90000.00"),
            DiscountService.calculate(new BigDecimal("90000.00"), "FIXED", new BigDecimal("100000"))
        );
    }

    @Test
    void rejectsInvalidPercent() {
        assertThrows(IllegalArgumentException.class, () ->
            DiscountService.calculate(BigDecimal.TEN, "PERCENT", new BigDecimal("101"))
        );
    }

    @Test
    void rejectsUnknownPolicy() {
        assertThrows(IllegalArgumentException.class, () ->
            DiscountService.calculate(BigDecimal.TEN, "UNKNOWN", BigDecimal.ONE)
        );
    }
}
