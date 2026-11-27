package com.smartparking.web.dto;

import com.smartparking.domain.SpaceStatus;
import jakarta.validation.constraints.NotNull;

public record SpaceStatusRequest(@NotNull SpaceStatus status) {
}
