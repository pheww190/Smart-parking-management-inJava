package com.smartparking.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record UtilizationResponse(
        Long lotId,
        String lotName,
        LocalDateTime from,
        LocalDateTime to,
        long sessions,
        long completedSessions,
        long activeSessions,
        BigDecimal revenue,
        double averageParkingMinutes,
        Integer peakHour,
        Map<String, Long> sessionsByVehicleType,
        List<SpaceUsage> busiestSpaces) {
}
