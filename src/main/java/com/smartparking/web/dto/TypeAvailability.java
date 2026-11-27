package com.smartparking.web.dto;

import com.smartparking.domain.VehicleType;

public record TypeAvailability(
        VehicleType type,
        long total,
        long available,
        long occupied,
        long reserved,
        long outOfService) {
}
