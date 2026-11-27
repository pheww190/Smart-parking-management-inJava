package com.smartparking.service;

import com.smartparking.exception.BusinessRuleException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Fee rules: the first {@code graceMinutes} are free, after that every started
 * hour is charged at the lot rate for the vehicle type.
 */
@Service
public class BillingService {

    public record FeeQuote(int parkedMinutes, int billedMinutes, BigDecimal fee) {
    }

    public FeeQuote quote(BigDecimal hourlyRate, LocalDateTime entry, LocalDateTime exit, int graceMinutes) {
        if (exit.isBefore(entry)) {
            throw new BusinessRuleException("Exit time cannot be before entry time");
        }
        int parkedMinutes = (int) Duration.between(entry, exit).toMinutes();
        int billable = Math.max(0, parkedMinutes - graceMinutes);
        if (billable == 0) {
            return new FeeQuote(parkedMinutes, 0, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }
        long hours = (billable + 59L) / 60L;
        BigDecimal fee = hourlyRate.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
        return new FeeQuote(parkedMinutes, billable, fee);
    }
}
