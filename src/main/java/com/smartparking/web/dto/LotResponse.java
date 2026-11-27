package com.smartparking.web.dto;

import java.math.BigDecimal;
import java.time.LocalTime;

public record LotResponse(
        Long id,
        String name,
        String address,
        String city,
        BigDecimal carHourlyRate,
        BigDecimal bikeHourlyRate,
        BigDecimal evHourlyRate,
        LocalTime opensAt,
        LocalTime closesAt,
        Integer graceMinutes,
        long totalSpaces,
        long availableSpaces) {
}
