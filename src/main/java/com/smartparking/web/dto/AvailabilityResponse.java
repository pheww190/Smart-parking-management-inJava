package com.smartparking.web.dto;

import java.util.List;

public record AvailabilityResponse(
        Long lotId,
        String lotName,
        long totalSpaces,
        long available,
        long occupied,
        long reserved,
        long outOfService,
        double occupancyPercent,
        List<TypeAvailability> byType) {
}
