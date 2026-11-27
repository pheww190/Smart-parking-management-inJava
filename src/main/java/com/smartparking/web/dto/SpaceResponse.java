package com.smartparking.web.dto;

import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.VehicleType;

public record SpaceResponse(
        Long id,
        String code,
        Integer floor,
        VehicleType type,
        SpaceStatus status,
        Long lotId) {
}
