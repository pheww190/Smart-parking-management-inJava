package com.smartparking.web.dto;

import com.smartparking.domain.VehicleType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SpaceRequest(
        @NotBlank @Size(max = 20) String code,
        @Min(0) Integer floor,
        @NotNull VehicleType type) {
}
