package com.smartparking.service;

import com.smartparking.domain.ParkingLot;
import com.smartparking.domain.ParkingSession;
import com.smartparking.domain.SessionStatus;
import com.smartparking.repository.ParkingSessionRepository;
import com.smartparking.web.dto.SpaceUsage;
import com.smartparking.web.dto.UtilizationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ParkingSessionRepository sessions;
    private final ParkingLotService lotService;

    public ReportService(ParkingSessionRepository sessions, ParkingLotService lotService) {
        this.sessions = sessions;
        this.lotService = lotService;
    }

    public UtilizationResponse utilization(Long lotId, LocalDateTime from, LocalDateTime to) {
        ParkingLot lot = lotService.require(lotId);
        if (!to.isAfter(from)) {
            throw new com.smartparking.exception.BusinessRuleException("'to' must be after 'from'");
        }

        List<ParkingSession> found =
                sessions.findByLotIdAndEntryTimeBetweenOrderByEntryTimeAsc(lotId, from, to);

        long completed = found.stream().filter(s -> s.getStatus() == SessionStatus.COMPLETED).count();
        long active = found.size() - completed;

        BigDecimal revenue = found.stream()
                .map(ParkingSession::getFee)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double averageMinutes = found.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED && s.getExitTime() != null)
                .mapToLong(s -> Duration.between(s.getEntryTime(), s.getExitTime()).toMinutes())
                .average()
                .orElse(0.0);

        Map<Integer, Long> byHour = new LinkedHashMap<>();
        Map<String, Long> byType = new LinkedHashMap<>();
        Map<String, long[]> perSpace = new LinkedHashMap<>();
        Map<String, BigDecimal> spaceRevenue = new LinkedHashMap<>();

        for (ParkingSession s : found) {
            byHour.merge(s.getEntryTime().getHour(), 1L, Long::sum);
            byType.merge(s.getVehicle().getType().name(), 1L, Long::sum);

            String code = s.getSpace().getCode();
            perSpace.computeIfAbsent(code, k -> new long[1])[0]++;
            BigDecimal fee = s.getFee() == null ? BigDecimal.ZERO : s.getFee();
            spaceRevenue.merge(code, fee, BigDecimal::add);
        }

        Integer peakHour = byHour.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

        List<SpaceUsage> busiest = new ArrayList<>();
        perSpace.forEach((code, count) -> busiest.add(
                new SpaceUsage(code, count[0], spaceRevenue.getOrDefault(code, BigDecimal.ZERO))));
        busiest.sort(Comparator.comparingLong(SpaceUsage::sessions).reversed());

        List<SpaceUsage> top = busiest.stream().limit(5).toList();

        return new UtilizationResponse(lot.getId(), lot.getName(), from, to, found.size(), completed, active,
                revenue.setScale(2, java.math.RoundingMode.HALF_UP),
                Math.round(averageMinutes * 10.0) / 10.0, peakHour, byType, top);
    }
}
