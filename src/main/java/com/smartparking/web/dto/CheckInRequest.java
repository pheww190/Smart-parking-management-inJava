package com.smartparking.web.dto;

import com.smartparking.domain.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CheckInRequest(
        @NotBlank @Size(max = 20) String licensePlate,
        VehicleType vehicleType,
        @Size(max = 120) String ownerName,
        @Size(max = 20) String contactNumber,
        @NotNull Long lotId,
        LocalDateTime entryTime) {
}
