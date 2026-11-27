package com.smartparking.web.dto;

import com.smartparking.domain.SessionStatus;
import com.smartparking.domain.VehicleType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SessionResponse(
        Long id,
        String licensePlate,
        VehicleType vehicleType,
        Long lotId,
        String lotName,
        String spaceCode,
        LocalDateTime entryTime,
        LocalDateTime exitTime,
        SessionStatus status,
        Integer billedMinutes,
        BigDecimal fee) {
}
