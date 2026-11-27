package com.smartparking.web.dto;

import com.smartparking.domain.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        String licensePlate,
        Long lotId,
        String lotName,
        String spaceCode,
        LocalDateTime startTime,
        LocalDateTime endTime,
        ReservationStatus status,
        Long sessionId) {
}
