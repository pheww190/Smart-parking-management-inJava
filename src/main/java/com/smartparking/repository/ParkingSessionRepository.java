package com.smartparking.repository;

import com.smartparking.domain.ParkingSession;
import com.smartparking.domain.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ParkingSessionRepository extends JpaRepository<ParkingSession, Long> {

    List<ParkingSession> findByStatusOrderByEntryTimeDesc(SessionStatus status);

    List<ParkingSession> findByLotIdAndStatusOrderByEntryTimeDesc(Long lotId, SessionStatus status);

    Optional<ParkingSession> findFirstByVehicleIdAndStatus(Long vehicleId, SessionStatus status);

    boolean existsBySpaceIdAndStatus(Long spaceId, SessionStatus status);

    List<ParkingSession> findByLotIdAndEntryTimeBetweenOrderByEntryTimeAsc(
            Long lotId, LocalDateTime from, LocalDateTime to);

    List<ParkingSession> findByEntryTimeBetweenOrderByEntryTimeAsc(LocalDateTime from, LocalDateTime to);

    @Query("select coalesce(sum(s.fee), 0) from ParkingSession s where s.lot.id = :lotId "
            + "and s.status = com.smartparking.domain.SessionStatus.COMPLETED "
            + "and s.entryTime between :from and :to")
    java.math.BigDecimal sumRevenue(@Param("lotId") Long lotId,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);
}
