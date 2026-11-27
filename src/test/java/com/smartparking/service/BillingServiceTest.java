package com.smartparking.service;

import com.smartparking.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BillingServiceTest {

    private final BillingService billing = new BillingService();
    private final LocalDateTime entry = LocalDateTime.of(2026, 11, 20, 10, 0);

    @Test
    void insideGracePeriodIsFree() {
        BillingService.FeeQuote quote = billing.quote(new BigDecimal("20.00"), entry, entry.plusMinutes(10), 15);

        assertEquals(0, quote.billedMinutes());
        assertEquals(0, new BigDecimal("0.00").compareTo(quote.fee()));
    }

    @Test
    void chargesEveryStartedHourAfterGrace() {
        BillingService.FeeQuote quote = billing.quote(new BigDecimal("20.00"), entry, entry.plusMinutes(150), 15);

        assertEquals(135, quote.billedMinutes());
        assertEquals(0, new BigDecimal("60.00").compareTo(quote.fee()));
    }

    @Test
    void oneMinuteOverAnHourIsBilledAsTwo() {
        BillingService.FeeQuote quote = billing.quote(new BigDecimal("10.00"), entry, entry.plusMinutes(76), 15);

        assertEquals(0, new BigDecimal("20.00").compareTo(quote.fee()));
    }

    @Test
    void exitBeforeEntryIsRejected() {
        assertThrows(BusinessRuleException.class,
                () -> billing.quote(new BigDecimal("20.00"), entry, entry.minusMinutes(5), 15));
    }
}
