package com.smartparking.web.dto;

import com.smartparking.domain.VehicleType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Creates {@code count} bays in one call, labelled {@code codePrefix} + 1..n.
 */
public record BulkSpaceRequest(
        @Min(0) Integer floor,
        @NotNull VehicleType type,
        @Min(1) @Max(500) Integer count,
        @Size(max = 10) String codePrefix) {
}
