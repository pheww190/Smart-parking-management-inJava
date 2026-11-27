package com.smartparking.web.dto;

import com.smartparking.domain.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ReservationRequest(
        @NotBlank @Size(max = 20) String licensePlate,
        @NotNull VehicleType vehicleType,
        @Size(max = 120) String ownerName,
        @NotNull Long lotId,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime) {
}
