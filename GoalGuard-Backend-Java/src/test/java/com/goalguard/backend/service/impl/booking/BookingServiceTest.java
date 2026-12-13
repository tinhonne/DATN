package com.goalguard.backend.service.impl.booking;

import java.math.BigDecimal;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingServiceTest {
    @Test
    void calculatesAmountsFromTheCourtRateAcrossPeakBoundary() {
        BigDecimal rate = new BigDecimal("100000.00");

        assertEquals(new BigDecimal("100000.00"), BookingServiceImpl.price(rate, LocalTime.of(15, 0), LocalTime.of(16, 0)));
        assertEquals(new BigDecimal("125000.00"), BookingServiceImpl.price(rate, LocalTime.of(16, 0), LocalTime.of(17, 0)));
        assertEquals(new BigDecimal("112500.00"), BookingServiceImpl.price(rate, LocalTime.of(15, 30), LocalTime.of(16, 30)));
    }

    @Test
    void roundsTheCombinedAmountToTheDatabaseScale() {
        assertEquals(new BigDecimal("0.02"),
            BookingServiceImpl.price(new BigDecimal("1.00"), LocalTime.of(16, 0), LocalTime.of(16, 1)));
    }
}
