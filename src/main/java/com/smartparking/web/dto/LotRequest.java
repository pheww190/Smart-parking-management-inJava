package com.smartparking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalTime;

public record LotRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 255) String address,
        @Size(max = 80) String city,
        @DecimalMin(value = "0.0", message = "must not be negative") BigDecimal carHourlyRate,
        @DecimalMin(value = "0.0", message = "must not be negative") BigDecimal bikeHourlyRate,
        @DecimalMin(value = "0.0", message = "must not be negative") BigDecimal evHourlyRate,
        LocalTime opensAt,
        LocalTime closesAt,
        @Min(0) @Max(120) Integer graceMinutes) {
}
